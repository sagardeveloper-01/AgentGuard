package com.agentguard.toolgateway.dto;

import java.util.Map;

public record ToolExecutionResponse(
        String requestId,
        String executionId,
        String status, // SUCCESS, DENIED, REQUIRE_APPROVAL, ERROR
        String decision,
        Map<String, Object> downstreamPayload,
        String explanation,
        long durationMicros
) {
    public static ToolExecutionResponse denied(String requestId, String explanation, long micros) {
        return new ToolExecutionResponse(requestId, null, "DENIED", "DENY", null, explanation, micros);
    }

    public static ToolExecutionResponse error(String requestId, String explanation, long micros) {
        return new ToolExecutionResponse(requestId, null, "ERROR", "ERROR", null, explanation, micros);
    }
}
