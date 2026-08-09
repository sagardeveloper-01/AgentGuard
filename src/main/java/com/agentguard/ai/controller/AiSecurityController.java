package com.agentguard.ai.controller;

import com.agentguard.ai.dto.*;
import com.agentguard.ai.service.AiSecurityAssisterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiSecurityController {

    private static final Logger log = LoggerFactory.getLogger(AiSecurityController.class);

    private final AiSecurityAssisterService aiSecurityAssisterService;

    public AiSecurityController(AiSecurityAssisterService aiSecurityAssisterService) {
        this.aiSecurityAssisterService = aiSecurityAssisterService;
    }

    @PostMapping("/extract-intent")
    public ResponseEntity<TaskIntent> extractTaskIntent(@RequestBody Map<String, String> body) {
        String task = body.getOrDefault("taskDescription", "");
        log.info("Requesting AI Task Intent Extraction for input length {}", task.length());
        TaskIntent intent = aiSecurityAssisterService.extractTaskIntent(task);
        return ResponseEntity.ok(intent);
    }

    @PostMapping("/recommend-capabilities")
    public ResponseEntity<CapabilityRecommendation> recommendCapabilities(@RequestBody Map<String, String> body) {
        String task = body.getOrDefault("taskDescription", "");
        log.info("Requesting AI Capability Recommendation for input length {}", task.length());
        CapabilityRecommendation recommendation = aiSecurityAssisterService.recommendCapabilities(task);
        return ResponseEntity.ok(recommendation);
    }

    @PostMapping("/explain-risk")
    public ResponseEntity<RiskExplanation> explainRisk(@RequestBody Map<String, Object> body) {
        String riskLevel = (String) body.getOrDefault("riskLevel", "HIGH");
        double riskScore = ((Number) body.getOrDefault("riskScore", 0.7)).doubleValue();
        @SuppressWarnings("unchecked")
        List<String> factors = (List<String>) body.getOrDefault("factors", List.of());

        RiskExplanation explanation = aiSecurityAssisterService.explainRisk(riskLevel, riskScore, factors);
        return ResponseEntity.ok(explanation);
    }

    @PostMapping("/summarize-incident")
    public ResponseEntity<SecurityIncidentSummary> summarizeIncident(@RequestBody Map<String, Object> body) {
        String incidentId = (String) body.getOrDefault("incidentId", "inc-001");
        @SuppressWarnings("unchecked")
        List<String> eventIds = (List<String>) body.getOrDefault("eventIds", List.of());

        SecurityIncidentSummary summary = aiSecurityAssisterService.summarizeIncident(incidentId, eventIds);
        return ResponseEntity.ok(summary);
    }

    @PostMapping("/scan-prompt")
    public ResponseEntity<PromptScanResult> scanPrompt(@RequestBody Map<String, String> body) {
        String prompt = body.getOrDefault("promptText", "");
        PromptScanResult result = aiSecurityAssisterService.scanPromptInjection(prompt);
        return ResponseEntity.ok(result);
    }
}
