package com.agentguard.approval.controller;

import com.agentguard.approval.dto.*;
import com.agentguard.approval.service.ApprovalWorkflowService;
import com.agentguard.security.principal.UserPrincipal;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/approval")
public class ApprovalController {

    private static final Logger log = LoggerFactory.getLogger(ApprovalController.class);

    private final ApprovalWorkflowService approvalWorkflowService;

    public ApprovalController(ApprovalWorkflowService approvalWorkflowService) {
        this.approvalWorkflowService = approvalWorkflowService;
    }

    @PostMapping("/request")
    public ResponseEntity<ApprovalResponse> createRequest(@Valid @RequestBody CreateApprovalRequest request,
                                                           @AuthenticationPrincipal UserPrincipal currentUser) {
        log.info("Received HITL approval request creation for capability: {}", request.requestedCapability());
        ApprovalResponse response = approvalWorkflowService.createApprovalRequest(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{requestId}")
    public ResponseEntity<ApprovalResponse> getRequest(@PathVariable String requestId) {
        log.info("Fetching HITL approval request details for ID: {}", requestId);
        ApprovalResponse response = approvalWorkflowService.getApprovalRequest(requestId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{requestId}/approve")
    public ResponseEntity<ApprovalResponse> approveRequest(@PathVariable String requestId,
                                                            @RequestBody(required = false) ApprovalDecisionRequest decisionRequest,
                                                            @AuthenticationPrincipal UserPrincipal approverUser) {
        log.info("User {} approving HITL request {}", approverUser.getUserId(), requestId);
        ApprovalResponse response = approvalWorkflowService.approveRequest(requestId, approverUser, decisionRequest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{requestId}/reject")
    public ResponseEntity<ApprovalResponse> rejectRequest(@PathVariable String requestId,
                                                           @RequestBody(required = false) ApprovalDecisionRequest decisionRequest,
                                                           @AuthenticationPrincipal UserPrincipal approverUser) {
        log.info("User {} rejecting HITL request {}", approverUser.getUserId(), requestId);
        ApprovalResponse response = approvalWorkflowService.rejectRequest(requestId, approverUser, decisionRequest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/callback")
    public ResponseEntity<ApprovalResponse> verifyCallback(@Valid @RequestBody ApprovalCallbackRequest callbackRequest) {
        log.info("Verifying HITL approval token callback for request {}", callbackRequest.requestId());
        ApprovalResponse response = approvalWorkflowService.validateAndConsumeApprovalToken(callbackRequest);
        return ResponseEntity.ok(response);
    }
}
