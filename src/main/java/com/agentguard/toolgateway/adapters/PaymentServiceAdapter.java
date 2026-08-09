package com.agentguard.toolgateway.adapters;

import com.agentguard.toolgateway.dto.ToolAdapterResponse;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class PaymentServiceAdapter implements DownstreamToolAdapter {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceAdapter.class);

    @Override
    public String getToolId() {
        return "PaymentService";
    }

    @Override
    public ToolAdapterResponse execute(ToolExecutionRequest request) {
        log.info("PaymentServiceAdapter executing action '{}' for request {}", request.action(), request.requestId());

        Map<String, Object> params = request.parameters() != null ? request.parameters() : Map.of();

        if ("refund".equalsIgnoreCase(request.action())) {
            Object amountObj = params.get("amount");
            if (amountObj == null) {
                return ToolAdapterResponse.error(400, "Missing required parameter 'amount' for payment refund.");
            }
            double amount = ((Number) amountObj).doubleValue();
            String currency = String.valueOf(params.getOrDefault("currency", "INR"));

            String refundId = "rfnd_" + UUID.randomUUID().toString().substring(0, 8);
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("refundId", refundId);
            responseData.put("status", "PROCESSED");
            responseData.put("refundedAmount", amount);
            responseData.put("currency", currency);
            responseData.put("processedAt", Instant.now().toString());

            return ToolAdapterResponse.ok(responseData);
        } else if ("read".equalsIgnoreCase(request.action())) {
            Map<String, Object> responseData = Map.of(
                    "paymentId", "pay_884920",
                    "status", "COMPLETED",
                    "amount", 1000.0,
                    "currency", "INR"
            );
            return ToolAdapterResponse.ok(responseData);
        }

        return ToolAdapterResponse.error(400, "Unsupported action '" + request.action() + "' on PaymentService.");
    }
}
