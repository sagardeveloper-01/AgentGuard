package com.agentguard.toolgateway.dto;

import java.util.Map;

public record ToolAdapterResponse(
        boolean success,
        int httpStatusCode,
        Map<String, Object> data,
        String errorMessage
) {
    public static ToolAdapterResponse ok(Map<String, Object> data) {
        return new ToolAdapterResponse(true, 200, data, null);
    }

    public static ToolAdapterResponse error(int code, String message) {
        return new ToolAdapterResponse(false, code, null, message);
    }
}
