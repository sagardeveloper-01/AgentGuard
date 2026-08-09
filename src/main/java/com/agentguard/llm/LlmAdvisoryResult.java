package com.agentguard.llm;

public record LlmAdvisoryResult(
        double promptInjectionRiskScore, // 0.0 to 1.0
        double intentDivergenceScore,   // 0.0 to 1.0
        boolean promptInjectionDetected,
        String reasoningSummary
) {
    public static LlmAdvisoryResult benign() {
        return new LlmAdvisoryResult(0.0, 0.0, false, "Semantic analysis found no prompt injection or goal divergence.");
    }

    public static LlmAdvisoryResult flagged(double risk, String reasoning) {
        return new LlmAdvisoryResult(risk, risk, true, reasoning);
    }
}
