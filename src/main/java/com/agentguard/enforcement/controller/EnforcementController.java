package com.agentguard.enforcement.controller;

import com.agentguard.enforcement.dto.EnforcementRequest;
import com.agentguard.enforcement.dto.EnforcementResponse;
import com.agentguard.enforcement.service.EnforcementEngine;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/enforce")
public class EnforcementController {

    private static final Logger log = LoggerFactory.getLogger(EnforcementController.class);

    private final EnforcementEngine enforcementEngine;

    public EnforcementController(EnforcementEngine enforcementEngine) {
        this.enforcementEngine = enforcementEngine;
    }

    @PostMapping
    public ResponseEntity<EnforcementResponse> evaluateAction(@Valid @RequestBody EnforcementRequest request) {
        log.info("Received tool execution evaluation request for agent: {}, task: {}, tool: {}",
                request.agentId(), request.taskId(), request.toolName());

        EnforcementResponse response = enforcementEngine.enforce(request);
        return ResponseEntity.ok(response);
    }
}
