package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SuspiciousParameterChangeEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public SuspiciousParameterChangeEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "SUSPICIOUS_PARAMETER_CHANGE";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.parameters() != null) {
            for (Object value : context.parameters().values()) {
                String valStr = String.valueOf(value);
                if (valStr.contains("..") || valStr.contains("SELECT *") || valStr.contains("DROP TABLE") || valStr.contains(";")) {
                    double weight = config.getWeightSuspiciousParameterChange();
                    return Optional.of(new RiskSignal(
                            getSignalType(),
                            "HIGH",
                            "Parameter payload contains suspicious path traversal or SQL injection patterns: " + valStr,
                            weight,
                            "Suspicious parameter pattern detected in tool request payload."
                    ));
                }
            }
        }
        return Optional.empty();
    }
}
