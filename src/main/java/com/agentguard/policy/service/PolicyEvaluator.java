package com.agentguard.policy.service;

public interface PolicyEvaluator {
    PolicyEvaluationResult evaluate(PolicyEvaluationContext context);
}
