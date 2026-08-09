package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class RepeatedDeniedActionsEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public RepeatedDeniedActionsEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "REPEATED_DENIED_ACTIONS";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.recentTrajectorySummary() != null && context.recentTrajectorySummary().contains("DENY")) {
            double weight = config.getWeightRepeatedDeniedActions();
            return Optional.of(new RiskSignal(
                    getSignalType(),
                    "HIGH",
                    "Recent trajectory history contains repeated DENIED authorization attempts.",
                    weight,
                    "Multiple security denials indicate probing or privilege boundary testing."
            ));
        }
        return Optional.empty();
    }
}
