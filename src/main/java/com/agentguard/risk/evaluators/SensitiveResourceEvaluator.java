package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class SensitiveResourceEvaluator implements RiskSignalEvaluator {

    private static final Set<String> SENSITIVE_RESOURCES = Set.of(
            "payroll", "security_credentials", "customer_pii", "audit_ledger", "production_db"
    );

    private final RiskEngineConfig config;

    public SensitiveResourceEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "SENSITIVE_RESOURCE";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.resource() != null && SENSITIVE_RESOURCES.contains(context.resource().toLowerCase())) {
            double weight = config.getWeightSensitiveResource();
            return Optional.of(new RiskSignal(
                    getSignalType(),
                    "HIGH",
                    "Target resource '" + context.resource() + "' is classified as restricted/sensitive.",
                    weight,
                    "Accessing restricted enterprise resource domains increases operational risk."
            ));
        }
        return Optional.empty();
    }
}
