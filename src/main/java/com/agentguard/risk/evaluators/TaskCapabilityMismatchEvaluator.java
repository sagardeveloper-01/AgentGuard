package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TaskCapabilityMismatchEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public TaskCapabilityMismatchEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "TASK_CAPABILITY_MISMATCH";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.taskId() != null && context.capabilityName() != null) {
            String task = context.taskId().toLowerCase();
            String cap = context.capabilityName().toLowerCase();

            // Detect mismatched capabilities (e.g. read-only status check task attempting payment refund or DB export)
            if ((task.contains("read") || task.contains("status")) && (cap.contains("export") || cap.contains("refund") || cap.contains("delete"))) {
                double weight = config.getWeightTaskCapabilityMismatch();
                return Optional.of(new RiskSignal(
                        getSignalType(),
                        "HIGH",
                        "Capability '" + context.capabilityName() + "' mismatches declared read-only task scope '" + context.taskId() + "'.",
                        weight,
                        "Agent is attempting an invasive/destructive operation outside declared task bounds."
                ));
            }
        }
        return Optional.empty();
    }
}
