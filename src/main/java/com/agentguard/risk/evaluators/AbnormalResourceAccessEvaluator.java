package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AbnormalResourceAccessEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public AbnormalResourceAccessEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "ABNORMAL_RESOURCE_ACCESS";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.parameters() != null && context.parameters().containsKey("targetDomain")) {
            String domain = String.valueOf(context.parameters().get("targetDomain"));
            if ("EXTERNAL_UNTRUSTED".equalsIgnoreCase(domain) || "ADMIN_CONSOLE".equalsIgnoreCase(domain)) {
                double weight = config.getWeightAbnormalResourceAccess();
                return Optional.of(new RiskSignal(
                        getSignalType(),
                        "HIGH",
                        "Target domain '" + domain + "' is outside assigned agent operational boundary.",
                        weight,
                        "Abnormal resource access attempt outside assigned operational domain."
                ));
            }
        }
        return Optional.empty();
    }
}
