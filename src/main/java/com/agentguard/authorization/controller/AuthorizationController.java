package com.agentguard.authorization.controller;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/authorize")
public class AuthorizationController {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationController.class);

    private final AuthorizationEngineService authorizationEngineService;

    public AuthorizationController(AuthorizationEngineService authorizationEngineService) {
        this.authorizationEngineService = authorizationEngineService;
    }

    @PostMapping
    public ResponseEntity<AuthorizationResult> authorizeRequest(@Valid @RequestBody AuthorizationContext context) {
        log.info("Received dynamic capability authorization request for capability: {} (agent: {}, task: {})",
                context.capabilityName(), context.agentId(), context.taskId());

        AuthorizationResult result = authorizationEngineService.authorize(context);
        return ResponseEntity.ok(result);
    }
}
