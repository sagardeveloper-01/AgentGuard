package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class SensitiveCapabilityEvaluator implements RiskSignalEvaluator {

    private static final Set<String> SENSITIVE_CAPABILITIES = Set.of(
            "database.export", "employee.read", "payment.refund", "system.admin", "security.revoke"
    );

    private final RiskEngineConfig config;

    public SensitiveCapabilityEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "SENSITIVE_CAPABILITY";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.capabilityName() != null && SENSITIVE_CAPABILITIES.contains(context.capabilityName().toLowerCase())) {
            double weight = config.getWeightSensitiveCapability();
            return Optional.of(new RiskSignal(
                    getSignalType(),
                    "HIGH",
                    "Capability '" + context.capabilityName() + "' is designated as high-sensitivity.",
                    weight,
                    "Executing high-sensitivity capability requires elevated scrutiny."
            ));
        }
        return Optional.empty();
    }
}
