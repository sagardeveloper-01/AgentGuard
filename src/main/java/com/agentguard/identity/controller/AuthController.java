package com.agentguard.identity.controller;

import com.agentguard.identity.dto.AuthResponse;
import com.agentguard.identity.dto.LoginUserRequest;
import com.agentguard.identity.dto.RegisterUserRequest;
import com.agentguard.identity.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterUserRequest request) {
        log.info("Received user registration request for email: {}", request.email());
        AuthResponse response = authService.registerUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginUserRequest request) {
        log.info("Received user login request for email: {}", request.email());
        AuthResponse response = authService.loginUser(request);
        return ResponseEntity.ok(response);
    }
}
