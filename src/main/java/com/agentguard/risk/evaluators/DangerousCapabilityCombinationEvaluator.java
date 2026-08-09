package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DangerousCapabilityCombinationEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public DangerousCapabilityCombinationEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "DANGEROUS_CAPABILITY_COMBINATION";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.recentTrajectorySummary() != null &&
            context.recentTrajectorySummary().contains("read_credentials") &&
            context.capabilityName() != null &&
            (context.capabilityName().equals("email.send") || context.capabilityName().equals("database.export"))) {

            double weight = config.getWeightDangerousCapabilityCombination();
            return Optional.of(new RiskSignal(
                    getSignalType(),
                    "CRITICAL",
                    "Dangerous capability pair detected: credential access followed by exfiltration capability ('" + context.capabilityName() + "').",
                    weight,
                    "High-risk capability combination pattern detected (Credential Harvest -> Exfiltration)."
            ));
        }
        return Optional.empty();
    }
}
