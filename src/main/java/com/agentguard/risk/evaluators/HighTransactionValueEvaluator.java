package com.agentguard.risk.evaluators;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskSignal;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class HighTransactionValueEvaluator implements RiskSignalEvaluator {

    private final RiskEngineConfig config;

    public HighTransactionValueEvaluator(RiskEngineConfig config) {
        this.config = config;
    }

    @Override
    public String getSignalType() {
        return "HIGH_TRANSACTION_VALUE";
    }

    @Override
    public Optional<RiskSignal> evaluate(AuthorizationContext context) {
        if (context.parameters() != null && context.parameters().containsKey("amount")) {
            Object amountObj = context.parameters().get("amount");
            if (amountObj instanceof Number number) {
                double amount = number.doubleValue();
                if (amount >= config.getHighTransactionValueAmount()) {
                    double weight = config.getWeightHighTransactionValue();
                    return Optional.of(new RiskSignal(
                            getSignalType(),
                            "HIGH",
                            "Transaction amount (" + amount + ") exceeds high-value threshold (" + config.getHighTransactionValueAmount() + ").",
                            weight,
                            "High monetary value operations require explicit approval verification."
                    ));
                }
            }
        }
        return Optional.empty();
    }
}
