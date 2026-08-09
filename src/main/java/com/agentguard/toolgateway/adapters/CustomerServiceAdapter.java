package com.agentguard.toolgateway.adapters;

import com.agentguard.toolgateway.dto.ToolAdapterResponse;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class CustomerServiceAdapter implements DownstreamToolAdapter {

    private static final Logger log = LoggerFactory.getLogger(CustomerServiceAdapter.class);

    @Override
    public String getToolId() {
        return "CustomerService";
    }

    @Override
    public ToolAdapterResponse execute(ToolExecutionRequest request) {
        log.info("CustomerServiceAdapter executing action '{}' for request {}", request.action(), request.requestId());

        Map<String, Object> params = request.parameters() != null ? request.parameters() : Map.of();

        if ("read".equalsIgnoreCase(request.action())) {
            String customerId = String.valueOf(params.getOrDefault("customerId", "cust_1001"));
            Map<String, Object> responseData = Map.of(
                    "customerId", customerId,
                    "name", "Alice Customer",
                    "email", "alice@enterprise.com",
                    "tier", "PREMIUM"
            );
            return ToolAdapterResponse.ok(responseData);
        } else if ("update".equalsIgnoreCase(request.action())) {
            String customerId = String.valueOf(params.getOrDefault("customerId", "cust_1001"));
            Map<String, Object> responseData = Map.of(
                    "customerId", customerId,
                    "status", "UPDATED",
                    "updatedFields", params.keySet()
            );
            return ToolAdapterResponse.ok(responseData);
        }

        return ToolAdapterResponse.error(400, "Unsupported action '" + request.action() + "' on CustomerService.");
    }
}
