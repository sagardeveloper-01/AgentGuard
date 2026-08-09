package com.agentguard.approval.service;

import com.agentguard.approval.domain.ApprovalPolicyEntity;
import com.agentguard.approval.domain.ApprovalRequestEntity;
import com.agentguard.approval.dto.*;
import com.agentguard.approval.repository.ApprovalPolicyRepository;
import com.agentguard.approval.repository.ApprovalRequestRepository;
import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.security.exception.ResourceNotFoundException;
import com.agentguard.security.principal.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
public class ApprovalWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(ApprovalWorkflowService.class);

    private final ApprovalRequestRepository approvalRequestRepository;
    private final ApprovalPolicyRepository approvalPolicyRepository;
    private final ObjectMapper objectMapper;
    private final AuditLedgerService auditLedgerService;

    public ApprovalWorkflowService(ApprovalRequestRepository approvalRequestRepository,
                                  ApprovalPolicyRepository approvalPolicyRepository,
                                  ObjectMapper objectMapper,
                                  AuditLedgerService auditLedgerService) {
        this.approvalRequestRepository = approvalRequestRepository;
        this.approvalPolicyRepository = approvalPolicyRepository;
        this.objectMapper = objectMapper;
        this.auditLedgerService = auditLedgerService;
    }

    @Transactional
    public ApprovalResponse createApprovalRequest(CreateApprovalRequest request, UserPrincipal currentUser) {
        String requestId = "app_req_" + UUID.randomUUID().toString().replace("-", "");
        String paramsHash = computeParametersHash(request.parameters());
        Instant expiresAt = Instant.now().plusSeconds(900); // 15-minute TTL

        ApprovalRequestEntity entity = ApprovalRequestEntity.builder()
                .requestId(requestId)
                .agentId(request.agentId())
                .userId(currentUser.getUserId())
                .taskId(request.taskId())
                .toolId(request.toolId())
                .requestedCapability(request.requestedCapability())
                .resource(request.resource())
                .action(request.action())
                .parametersHash(paramsHash)
                .riskLevel(request.riskLevel() != null ? request.riskLevel() : "HIGH")
                .policyExplanation(request.policyExplanation())
                .status("PENDING")
                .expiresAt(expiresAt)
                .tokenUsed(false)
                .build();

        ApprovalRequestEntity saved = approvalRequestRepository.save(entity);
        log.info("Created HITL approval request {} for capability {} (expires at {})", requestId, request.requestedCapability(), expiresAt);

        auditLedgerService.recordAuditEntry(
                request.agentId(), currentUser.getUserId(), request.taskId(),
                request.requestedCapability(), "REQUIRE_APPROVAL", "REQUIRE_APPROVAL", 0.7,
                Map.of("requestId", requestId, "expiresAt", expiresAt.toString()));

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public ApprovalResponse getApprovalRequest(String requestId) {
        ApprovalRequestEntity entity = approvalRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request '" + requestId + "' not found."));
        return mapToResponse(entity);
    }

    @Transactional
    public ApprovalResponse approveRequest(String requestId, UserPrincipal approverUser, ApprovalDecisionRequest decisionRequest) {
        ApprovalRequestEntity entity = approvalRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request '" + requestId + "' not found."));

        if (!"PENDING".equalsIgnoreCase(entity.getStatus())) {
            throw new IllegalStateException("Cannot approve request in status: " + entity.getStatus());
        }

        if (entity.getExpiresAt().isBefore(Instant.now())) {
            entity.setStatus("EXPIRED");
            approvalRequestRepository.save(entity);
            throw new IllegalStateException("Cannot approve expired request.");
        }

        // 1. Self-Approval Prohibition Security Check
        List<ApprovalPolicyEntity> policies = approvalPolicyRepository.findByCapabilityName(entity.getRequestedCapability());
        boolean allowSelf = policies.stream().anyMatch(ApprovalPolicyEntity::getAllowSelfApproval);

        if (!allowSelf && approverUser.getUserId().equals(entity.getUserId())) {
            log.warn("Self-Approval Blocked: User {} attempted to approve own request {}", approverUser.getUserId(), requestId);
            throw new AccessDeniedException("Self-Approval Prohibition: Requesting user cannot approve their own security approval request.");
        }

        // 2. Role & Privilege Boundary Check
        boolean hasPrivilege = approverUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SECURITY_OFFICER") || a.getAuthority().equals("ROLE_ADMIN"));

        if (!hasPrivilege) {
            throw new AccessDeniedException("Privilege Boundary: User requires ROLE_SECURITY_OFFICER or ROLE_ADMIN to approve security requests.");
        }

        // 3. Generate Cryptographic Single-Use Token
        String token = "app_tok_" + UUID.randomUUID().toString().replace("-", "");
        entity.setStatus("APPROVED");
        entity.setApproverUserId(approverUser.getUserId());
        entity.setApprovalToken(token);
        entity.setTokenUsed(false);

        ApprovalRequestEntity updated = approvalRequestRepository.save(entity);
        log.info("Approved HITL request {} by user {} (token generated)", requestId, approverUser.getUserId());

        auditLedgerService.recordAuditEntry(
                entity.getAgentId(), approverUser.getUserId(), entity.getTaskId(),
                entity.getRequestedCapability(), "APPROVE", "ALLOW", 0.0,
                Map.of("requestId", requestId, "approvalToken", token));

        return mapToResponse(updated);
    }

    @Transactional
    public ApprovalResponse rejectRequest(String requestId, UserPrincipal approverUser, ApprovalDecisionRequest decisionRequest) {
        ApprovalRequestEntity entity = approvalRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request '" + requestId + "' not found."));

        if (!"PENDING".equalsIgnoreCase(entity.getStatus())) {
            throw new IllegalStateException("Cannot reject request in status: " + entity.getStatus());
        }

        entity.setStatus("REJECTED");
        entity.setApproverUserId(approverUser.getUserId());
        entity.setRejectionReason(decisionRequest != null ? decisionRequest.rejectionReason() : "Security review rejection");

        ApprovalRequestEntity updated = approvalRequestRepository.save(entity);
        log.info("Rejected HITL request {} by user {}", requestId, approverUser.getUserId());

        auditLedgerService.recordAuditEntry(
                entity.getAgentId(), approverUser.getUserId(), entity.getTaskId(),
                entity.getRequestedCapability(), "REJECT", "DENY", 0.9,
                Map.of("requestId", requestId, "reason", entity.getRejectionReason()));

        return mapToResponse(updated);
    }

    @Transactional
    public ApprovalResponse validateAndConsumeApprovalToken(ApprovalCallbackRequest callbackRequest) {
        ApprovalRequestEntity entity = approvalRequestRepository.findByApprovalToken(callbackRequest.approvalToken())
                .orElseThrow(() -> new AccessDeniedException("Invalid approval token."));

        if (Boolean.TRUE.equals(entity.getTokenUsed())) {
            log.warn("Single-Use Token Replay Blocked for request {}", entity.getRequestId());
            throw new AccessDeniedException("Replay Protection: Single-use approval token has already been consumed.");
        }

        if (!"APPROVED".equalsIgnoreCase(entity.getStatus())) {
            throw new AccessDeniedException("Cannot execute request with status: " + entity.getStatus());
        }

        if (entity.getExpiresAt().isBefore(Instant.now())) {
            entity.setStatus("EXPIRED");
            approvalRequestRepository.save(entity);
            throw new AccessDeniedException("Approval request has expired.");
        }

        // Parameter Hash Snapshot Verification
        String incomingHash = computeParametersHash(callbackRequest.parameters());
        if (!entity.getParametersHash().equals(incomingHash)) {
            log.warn("Parameter Tampering Detected! Stored hash: {}, Incoming hash: {}", entity.getParametersHash(), incomingHash);
            throw new AccessDeniedException("Parameter Tampering Detected: Request parameters do not match approved parameters snapshot.");
        }

        // Mark token as used (single-use)
        entity.setTokenUsed(true);
        ApprovalRequestEntity updated = approvalRequestRepository.save(entity);
        log.info("Consumed single-use approval token for request {}", entity.getRequestId());

        return mapToResponse(updated);
    }

    public String computeParametersHash(Map<String, Object> parameters) {
        try {
            // Canonical JSON of empty map is "{}" — hash it rather than returning a literal sentinel.
            String json = objectMapper.writeValueAsString(
                    parameters != null ? new TreeMap<>(parameters) : Collections.emptyMap());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(json.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            // Do NOT return a predictable sentinel — that creates a bypass where two
            // failed hashes are equal. Propagate as an internal error instead.
            throw new IllegalStateException("Failed to compute parameter snapshot hash", e);
        }
    }

    private ApprovalResponse mapToResponse(ApprovalRequestEntity entity) {
        return new ApprovalResponse(
                entity.getRequestId(),
                entity.getAgentId(),
                entity.getUserId(),
                entity.getTaskId(),
                entity.getToolId(),
                entity.getRequestedCapability(),
                entity.getResource(),
                entity.getAction(),
                entity.getRiskLevel(),
                entity.getPolicyExplanation(),
                entity.getStatus(),
                entity.getExpiresAt(),
                entity.getApproverUserId(),
                entity.getRejectionReason(),
                entity.getApprovalToken(),
                entity.getTokenUsed(),
                entity.getCreatedAt()
        );
    }
}
