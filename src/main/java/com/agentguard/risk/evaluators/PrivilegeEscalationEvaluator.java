package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PrivilegeEscalationEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public PrivilegeEscalationEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "PRIVILEGE_ESCALATION_ATTEMPT";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.recentTrajectorySummary() != null &&
            context.recentTrajectorySummary().contains("customer.read") &&
            context.capabilityName() != null &&
            (context.capabilityName().equals("database.export") || context.capabilityName().equals("system.admin"))) {

            double weight = config.getWeightPrivilegeEscalationAttempt();
            return Optional.of(new RiskSignal(
                    getSignalType(),
                    "CRITICAL",
                    "Sequence indicates privilege escalation progression: read tool -> admin/export capability.",
                    weight,
                    "Privilege escalation pattern detected in tool execution trajectory."
            ));
        }
        return Optional.empty();
    }
}
