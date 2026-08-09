package com.agentguard.toolgateway.adapters;

import com.agentguard.toolgateway.dto.ToolAdapterResponse;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class EmailServiceAdapter implements DownstreamToolAdapter {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceAdapter.class);

    @Override
    public String getToolId() {
        return "EmailService";
    }

    @Override
    public ToolAdapterResponse execute(ToolExecutionRequest request) {
        log.info("EmailServiceAdapter executing action '{}' for request {}", request.action(), request.requestId());

        Map<String, Object> params = request.parameters() != null ? request.parameters() : Map.of();

        if ("send".equalsIgnoreCase(request.action())) {
            String to = String.valueOf(params.get("to"));
            if (to == null || to.isBlank() || "null".equals(to)) {
                return ToolAdapterResponse.error(400, "Missing recipient 'to' parameter for EmailService.");
            }
            String messageId = "msg_" + UUID.randomUUID().toString().substring(0, 8);
            Map<String, Object> responseData = Map.of(
                    "messageId", messageId,
                    "recipient", to,
                    "status", "SENT"
            );
            return ToolAdapterResponse.ok(responseData);
        }

        return ToolAdapterResponse.error(400, "Unsupported action '" + request.action() + "' on EmailService.");
    }
}
