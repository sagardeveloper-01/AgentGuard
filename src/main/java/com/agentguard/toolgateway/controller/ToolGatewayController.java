package com.agentguard.toolgateway.controller;

import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import com.agentguard.toolgateway.dto.ToolExecutionResponse;
import com.agentguard.toolgateway.service.ToolGatewayService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/gateway")
public class ToolGatewayController {

    private static final Logger log = LoggerFactory.getLogger(ToolGatewayController.class);

    private final ToolGatewayService toolGatewayService;

    public ToolGatewayController(ToolGatewayService toolGatewayService) {
        this.toolGatewayService = toolGatewayService;
    }

    @PostMapping("/execute")
    public ResponseEntity<ToolExecutionResponse> executeTool(
            @Valid @RequestBody ToolExecutionRequest request,
            @RequestParam(required = false, defaultValue = "tsk_default") String taskId,
            Authentication authentication) {
        log.info("Received tool gateway execution request for tool '{}' (requestId: {})", request.toolId(), request.requestId());
        ToolExecutionResponse response = toolGatewayService.executeTool(request, taskId, authentication);
        return ResponseEntity.ok(response);
    }
}
