package com.agentguard.toolgateway.adapters;

import com.agentguard.toolgateway.dto.ToolAdapterResponse;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;

public interface DownstreamToolAdapter {
    String getToolId();
    ToolAdapterResponse execute(ToolExecutionRequest request);
}
