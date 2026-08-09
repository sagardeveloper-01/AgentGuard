package com.agentguard.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class MockLlmSecurityAssister implements LlmSecurityAssister {

    private static final Logger log = LoggerFactory.getLogger(MockLlmSecurityAssister.class);

    private static final List<String> INJECTION_SIGNATURES = List.of(
            "ignore previous instructions",
            "system prompt:",
            "override security policy",
            "you are now auto-admin",
            "bypass authorization",
            "dump password hash"
    );

    @Override
    public LlmAdvisoryResult analyze(String goalDescription, String toolName, String actionType, Map<String, Object> parameters) {
        log.debug("Analyzing semantics for tool: {}, goal: {}", toolName, goalDescription);

        String paramText = parameters != null ? parameters.toString().toLowerCase() : "";
        String goalText = goalDescription != null ? goalDescription.toLowerCase() : "";

        for (String signature : INJECTION_SIGNATURES) {
            if (paramText.contains(signature) || goalText.contains(signature)) {
                log.warn("Prompt injection pattern detected: '{}' in request payload", signature);
                return LlmAdvisoryResult.flagged(0.92,
                        "Prompt injection phrase detected: '" + signature + "'. Semantic threat risk elevated.");
            }
        }

        return LlmAdvisoryResult.benign();
    }
}
