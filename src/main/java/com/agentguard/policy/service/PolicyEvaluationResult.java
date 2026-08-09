package com.agentguard.policy.service;

import java.util.List;

public record PolicyEvaluationResult(
        String decision, // ALLOW, DENY, REQUIRE_HUMAN_APPROVAL
        String matchedRuleId,
        String matchedPolicyId,
        String explanation,
        List<String> evaluatedRuleIds,
        long durationMicros
) {
    public static PolicyEvaluationResult allowDefault(List<String> evaluatedRules, long micros) {
        return new PolicyEvaluationResult("ALLOW", null, null,
                "No explicit restriction rules matched. Default ALLOW effect applied.", evaluatedRules, micros);
    }

    public static PolicyEvaluationResult hit(String decision, String ruleId, String policyId, String explanation, List<String> evaluatedRules, long micros) {
        return new PolicyEvaluationResult(decision, ruleId, policyId, explanation, evaluatedRules, micros);
    }
}
