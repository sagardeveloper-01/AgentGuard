package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.dto.RiskSignal;

import java.util.Optional;

public interface RiskSignalEvaluator {
    String getSignalType();
    Optional<RiskSignal> evaluate(AuthorizationContext context);
}
