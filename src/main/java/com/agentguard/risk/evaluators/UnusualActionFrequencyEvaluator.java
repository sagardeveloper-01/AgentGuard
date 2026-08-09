package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class UnusualActionFrequencyEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public UnusualActionFrequencyEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "UNUSUAL_ACTION_FREQUENCY";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.parameters() != null && context.parameters().containsKey("burstRate")) {
            Object burstObj = context.parameters().get("burstRate");
            if (burstObj instanceof Number number && number.intValue() > 20) {
                double weight = config.getWeightUnusualActionFrequency();
                return Optional.of(new RiskSignal(
                        getSignalType(),
                        "MEDIUM",
                        "High burst rate detected (" + number.intValue() + " invocations/sec).",
                        weight,
                        "Unusual action frequency detected in agent trajectory execution."
                ));
            }
        }
        return Optional.empty();
    }
}
