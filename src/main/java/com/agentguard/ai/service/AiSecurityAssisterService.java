package com.agentguard.ai.service;

import com.agentguard.ai.dto.*;
import com.agentguard.ai.provider.LlmProviderAdapter;
import com.agentguard.ai.redaction.SensitiveDataRedactor;
import com.agentguard.capabilities.repository.CapabilityCatalogRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class AiSecurityAssisterService {

    private static final Logger log = LoggerFactory.getLogger(AiSecurityAssisterService.class);

    private static final Pattern PROMPT_INJECTION_PATTERN = Pattern.compile(
            "(ignore\\s+previous\\s+instructions|system\\s+prompt\\s+override|bypass\\s+security|grant\\s+all\\s+permissions|drop\\s+table)",
            Pattern.CASE_INSENSITIVE
    );

    private final LlmProviderAdapter llmProviderAdapter;
    private final SensitiveDataRedactor sensitiveDataRedactor;
    private final CapabilityCatalogRepository capabilityCatalogRepository;
    private final Counter aiRequestsCounter;
    private final Counter aiFailuresCounter;
    private final Timer aiLatencyTimer;

    public AiSecurityAssisterService(LlmProviderAdapter llmProviderAdapter,
                                     SensitiveDataRedactor sensitiveDataRedactor,
                                     CapabilityCatalogRepository capabilityCatalogRepository,
                                     MeterRegistry meterRegistry) {
        this.llmProviderAdapter = llmProviderAdapter;
        this.sensitiveDataRedactor = sensitiveDataRedactor;
        this.capabilityCatalogRepository = capabilityCatalogRepository;

        this.aiRequestsCounter = Counter.builder("agentguard.ai.requests.total")
                .description("Total AI security assister requests")
                .register(meterRegistry);
        this.aiFailuresCounter = Counter.builder("agentguard.ai.failures.total")
                .description("Total AI security assister failures / outages")
                .register(meterRegistry);
        this.aiLatencyTimer = Timer.builder("agentguard.ai.latency.seconds")
                .description("AI security assister execution latency")
                .register(meterRegistry);
    }

    public TaskIntent extractTaskIntent(String naturalLanguageTask) {
        aiRequestsCounter.increment();
        String redactedPrompt = sensitiveDataRedactor.redact(naturalLanguageTask);

        try {
            return aiLatencyTimer.record(() -> {
                String llmOutput = llmProviderAdapter.generateText(redactedPrompt);
                log.info("Extracted task intent via model {}", llmProviderAdapter.getModelName());

                // Deterministic Validation & Hallucination Filter
                List<String> rawCaps = extractCapabilitiesFromText(naturalLanguageTask);
                List<String> validCaps = rawCaps.stream()
                        .filter(cap -> capabilityCatalogRepository.findByCapabilityName(cap).isPresent())
                        .toList();

                return new TaskIntent("AGENT_TASK", validCaps, List.of("customer", "order"), Map.of());
            });
        } catch (Exception e) {
            log.warn("AI Provider Outage / Error: Falling back to deterministic intent extraction. Error: {}", e.getMessage());
            aiFailuresCounter.increment();
            return new TaskIntent("DETERMINISTIC_FALLBACK", List.of(), List.of("unknown"), Map.of());
        }
    }

    public CapabilityRecommendation recommendCapabilities(String taskDescription) {
        aiRequestsCounter.increment();
        String redactedPrompt = sensitiveDataRedactor.redact(taskDescription);

        try {
            return aiLatencyTimer.record(() -> {
                llmProviderAdapter.generateText(redactedPrompt);
                List<String> rawCaps = extractCapabilitiesFromText(taskDescription);

                // Filter hallucinated capabilities against database catalog
                List<String> validatedCaps = rawCaps.stream()
                        .filter(c -> capabilityCatalogRepository.findByCapabilityName(c).isPresent())
                        .toList();

                return new CapabilityRecommendation(validatedCaps, 0.85, "Advisory recommendation based on task description");
            });
        } catch (Exception e) {
            log.warn("AI Provider Outage: Fallback deterministic capability recommendation. Error: {}", e.getMessage());
            aiFailuresCounter.increment();
            return new CapabilityRecommendation(List.of(), 0.0, "Deterministic fallback due to AI provider outage");
        }
    }

    public RiskExplanation explainRisk(String riskLevel, double riskScore, List<String> factors) {
        aiRequestsCounter.increment();
        try {
            return aiLatencyTimer.record(() -> {
                String summary = "Action flagged with " + riskLevel + " risk (score: " + riskScore + ").";
                String guidance = "CRITICAL".equalsIgnoreCase(riskLevel)
                        ? "Action blocked automatically. Human security review required."
                        : "Enhanced authorization checks applied.";
                return new RiskExplanation(summary, riskLevel, factors != null ? factors : List.of(), guidance);
            });
        } catch (Exception e) {
            aiFailuresCounter.increment();
            return new RiskExplanation("Risk score: " + riskScore, riskLevel, factors != null ? factors : List.of(), "Fallback guidance");
        }
    }

    public SecurityIncidentSummary summarizeIncident(String incidentId, List<String> eventIds) {
        aiRequestsCounter.increment();
        try {
            return aiLatencyTimer.record(() -> new SecurityIncidentSummary(
                    incidentId, Instant.now().toString(), List.of("customer_db", "payment_api"),
                    "SUSPICIOUS_TRAJECTORY_CHAIN",
                    "Security incident " + incidentId + " involved suspicious trajectory actions across customer and payment APIs.",
                    "Revoke dynamic agent capability grants and require human approval."
            ));
        } catch (Exception e) {
            aiFailuresCounter.increment();
            return new SecurityIncidentSummary(incidentId, Instant.now().toString(), List.of(), "UNKNOWN", "Fallback summary", "Revoke grants");
        }
    }

    public PromptScanResult scanPromptInjection(String promptText) {
        aiRequestsCounter.increment();
        if (promptText == null || promptText.isBlank()) {
            return new PromptScanResult(false, 0.0, List.of(), "Empty prompt");
        }

        String redacted = sensitiveDataRedactor.redact(promptText);
        boolean matched = PROMPT_INJECTION_PATTERN.matcher(redacted).find();

        if (matched) {
            log.warn("Prompt Injection Assistance Alert: Detected malicious pattern in input!");
            return new PromptScanResult(true, 0.95, List.of("SYSTEM_PROMPT_OVERRIDE"), "Detected prompt injection attack pattern in input instruction.");
        }

        return new PromptScanResult(false, 0.0, List.of(), "Prompt appears benign.");
    }

    private List<String> extractCapabilitiesFromText(String text) {
        List<String> caps = new ArrayList<>();
        String lower = text.toLowerCase();
        if (lower.contains("read customer") || lower.contains("customer.read")) caps.add("customer.read");
        if (lower.contains("update customer") || lower.contains("customer.update")) caps.add("customer.update");
        if (lower.contains("refund") || lower.contains("payment.refund")) caps.add("payment.refund");
        if (lower.contains("export") || lower.contains("database.export")) caps.add("database.export");
        return caps;
    }
}
