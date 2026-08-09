package com.agentguard.toolgateway.adapters;

import com.agentguard.toolgateway.dto.ToolAdapterResponse;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OrderServiceAdapter implements DownstreamToolAdapter {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceAdapter.class);

    @Override
    public String getToolId() {
        return "OrderService";
    }

    @Override
    public ToolAdapterResponse execute(ToolExecutionRequest request) {
        log.info("OrderServiceAdapter executing action '{}' for request {}", request.action(), request.requestId());

        Map<String, Object> params = request.parameters() != null ? request.parameters() : Map.of();

        if ("read".equalsIgnoreCase(request.action())) {
            String orderId = String.valueOf(params.getOrDefault("orderId", "ord_5501"));
            Map<String, Object> responseData = Map.of(
                    "orderId", orderId,
                    "orderState", "COMPLETED",
                    "totalAmount", 1000.0,
                    "currency", "INR"
            );
            return ToolAdapterResponse.ok(responseData);
        } else if ("cancel".equalsIgnoreCase(request.action())) {
            String orderId = String.valueOf(params.getOrDefault("orderId", "ord_5501"));
            Map<String, Object> responseData = Map.of(
                    "orderId", orderId,
                    "status", "CANCELLED",
                    "cancellationReason", params.getOrDefault("reason", "Customer request")
            );
            return ToolAdapterResponse.ok(responseData);
        }

        return ToolAdapterResponse.error(400, "Unsupported action '" + request.action() + "' on OrderService.");
    }
}
