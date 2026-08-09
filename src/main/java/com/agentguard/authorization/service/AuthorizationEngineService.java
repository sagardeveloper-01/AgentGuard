package com.agentguard.authorization.service;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.capabilities.domain.CapabilityCatalogEntity;
import com.agentguard.capabilities.domain.DynamicCapabilityGrantEntity;
import com.agentguard.capabilities.repository.CapabilityCatalogRepository;
import com.agentguard.capabilities.repository.DynamicCapabilityGrantRepository;
import com.agentguard.capabilities.service.ParameterConstraintEvaluator;
import com.agentguard.capabilities.service.ParameterConstraintResult;
import com.agentguard.identity.domain.AgentEntity;
import com.agentguard.identity.domain.TaskContextEntity;
import com.agentguard.identity.domain.UserEntity;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.identity.repository.TaskContextRepository;
import com.agentguard.identity.repository.UserRepository;
import com.agentguard.policy.service.PolicyEvaluationContext;
import com.agentguard.policy.service.PolicyEvaluationResult;
import com.agentguard.policy.service.PolicyEvaluator;
import com.agentguard.risk.dto.RiskAssessment;
import com.agentguard.risk.service.ExplainableRiskEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthorizationEngineService {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationEngineService.class);

    private final UserRepository userRepository;
    private final AgentRepository agentRepository;
    private final TaskContextRepository taskContextRepository;
    private final CapabilityCatalogRepository capabilityCatalogRepository;
    private final DynamicCapabilityGrantRepository dynamicCapabilityGrantRepository;
    private final ParameterConstraintEvaluator parameterConstraintEvaluator;
    private final PolicyEvaluator policyEvaluator;
    private final ExplainableRiskEngine explainableRiskEngine;
    private final AuditLedgerService auditLedgerService;

    public AuthorizationEngineService(UserRepository userRepository,
                                       AgentRepository agentRepository,
                                       TaskContextRepository taskContextRepository,
                                       CapabilityCatalogRepository capabilityCatalogRepository,
                                       DynamicCapabilityGrantRepository dynamicCapabilityGrantRepository,
                                       ParameterConstraintEvaluator parameterConstraintEvaluator,
                                       PolicyEvaluator policyEvaluator,
                                       ExplainableRiskEngine explainableRiskEngine,
                                       AuditLedgerService auditLedgerService) {
        this.userRepository = userRepository;
        this.agentRepository = agentRepository;
        this.taskContextRepository = taskContextRepository;
        this.capabilityCatalogRepository = capabilityCatalogRepository;
        this.dynamicCapabilityGrantRepository = dynamicCapabilityGrantRepository;
        this.parameterConstraintEvaluator = parameterConstraintEvaluator;
        this.policyEvaluator = policyEvaluator;
        this.explainableRiskEngine = explainableRiskEngine;
        this.auditLedgerService = auditLedgerService;
    }

    @Transactional
    public AuthorizationResult authorize(AuthorizationContext context) {
        long startTime = System.nanoTime();
        List<String> denials = new ArrayList<>();
        List<String> constraints = new ArrayList<>();
        List<String> matchedPolicies = new ArrayList<>();
        List<String> matchedCapabilities = new ArrayList<>();

        Instant now = context.timestamp() != null ? context.timestamp() : Instant.now();

        // 1. User Authentication & Authorization Check
        Optional<UserEntity> userOpt = userRepository.findById(context.userId());
        if (userOpt.isEmpty() || !"ACTIVE".equalsIgnoreCase(userOpt.get().getStatus())) {
            denials.add("User account '" + context.userId() + "' is invalid, inactive, or unauthorized.");
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: User principal is invalid or unauthorized.", denials, durationMicros);
        }

        // 2. Agent Authentication & Ownership Check
        Optional<AgentEntity> agentOpt = agentRepository.findById(context.agentId());
        if (agentOpt.isEmpty()) {
            denials.add("Agent '" + context.agentId() + "' does not exist.");
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Agent does not exist.", denials, durationMicros);
        }

        AgentEntity agent = agentOpt.get();
        if ("SUSPENDED".equalsIgnoreCase(agent.getStatus()) || "REVOKED".equalsIgnoreCase(agent.getStatus())) {
            denials.add("Agent '" + context.agentId() + "' is in inactive state: " + agent.getStatus());
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Agent is " + agent.getStatus() + ".", denials, durationMicros);
        }

        if (agent.getOwnerUserId() != null && !agent.getOwnerUserId().equals(context.userId())) {
            denials.add("Agent '" + context.agentId() + "' belongs to another user ('" + agent.getOwnerUserId() + "'). Cross-agent access denied.");
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Agent ownership mismatch.", denials, durationMicros);
        }

        // 3. Task Context Check
        Optional<TaskContextEntity> taskOpt = taskContextRepository.findByTaskId(context.taskId());
        if (taskOpt.isEmpty()) {
            denials.add("TaskContext '" + context.taskId() + "' does not exist.");
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Task context does not exist.", denials, durationMicros);
        }

        TaskContextEntity task = taskOpt.get();
        if ("COMPLETED".equalsIgnoreCase(task.getStatus()) || "TERMINATED".equalsIgnoreCase(task.getStatus()) || "EXPIRED".equalsIgnoreCase(task.getStatus())) {
            denials.add("Task '" + context.taskId() + "' is inactive/expired with status: " + task.getStatus());
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Task scope is inactive or expired.", denials, durationMicros);
        }

        // 4. Dynamic Capability Grant Lookup & State Check
        Optional<DynamicCapabilityGrantEntity> grantOpt = dynamicCapabilityGrantRepository
                .findByAgentIdAndTaskIdAndCapabilityNameAndStatus(context.agentId(), context.taskId(), context.capabilityName(), "ACTIVE");

        if (grantOpt.isEmpty()) {
            denials.add("No active dynamic capability grant found for capability '" + context.capabilityName() + "' on task '" + context.taskId() + "'.");
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Missing capability grant for task.", denials, durationMicros);
        }

        DynamicCapabilityGrantEntity grant = grantOpt.get();

        if (grant.getExpiresAt().isBefore(now)) {
            grant.setStatus("EXPIRED");
            dynamicCapabilityGrantRepository.save(grant);
            denials.add("Capability grant '" + grant.getGrantId() + "' expired at " + grant.getExpiresAt());
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Capability grant has expired.", denials, durationMicros);
        }

        if (grant.getCurrentInvocations() >= grant.getMaxInvocations()) {
            grant.setStatus("EXHAUSTED");
            dynamicCapabilityGrantRepository.save(grant);
            denials.add("Capability grant maximum invocation count (" + grant.getMaxInvocations() + ") exceeded.");
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Maximum capability invocations exceeded.", denials, durationMicros);
        }

        matchedCapabilities.add(grant.getGrantId() + ":" + grant.getCapabilityName());

        // 5. Capability System Catalog & Resource/Action Match
        Optional<CapabilityCatalogEntity> catalogOpt = capabilityCatalogRepository.findByCapabilityName(context.capabilityName());
        if (catalogOpt.isPresent()) {
            CapabilityCatalogEntity catalogItem = catalogOpt.get();
            if (context.resource() != null && !catalogItem.getResourceType().equalsIgnoreCase(context.resource())) {
                denials.add("Resource mismatch: Requested '" + context.resource() + "' does not match capability resource type '" + catalogItem.getResourceType() + "'.");
                long durationMicros = (System.nanoTime() - startTime) / 1000;
                return recordAndDeny(context, "DENY: Resource mismatch for capability.", denials, durationMicros);
            }
            if (context.action() != null && !catalogItem.getAction().equalsIgnoreCase(context.action())) {
                denials.add("Action mismatch: Requested '" + context.action() + "' does not match capability action '" + catalogItem.getAction() + "'.");
                long durationMicros = (System.nanoTime() - startTime) / 1000;
                return recordAndDeny(context, "DENY: Action mismatch for capability.", denials, durationMicros);
            }
        }

        // 6. Parameter Constraints Evaluation
        ParameterConstraintResult constraintResult = parameterConstraintEvaluator.evaluate(
                grant.getParameterConstraintsJson(), context.parameters());

        if (!constraintResult.valid()) {
            denials.add(constraintResult.reason());
            constraints.add(grant.getParameterConstraintsJson());
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Parameter constraint violation. " + constraintResult.reason(), denials, durationMicros);
        }

        // 7. ABAC Policy & Deny-Overrides Check
        PolicyEvaluationContext policyContext = new PolicyEvaluationContext(
                context.agentId(), context.userId(), context.taskId(),
                context.capabilityName(), context.action(), context.parameters());

        PolicyEvaluationResult policyResult = policyEvaluator.evaluate(policyContext);
        if (policyResult.matchedPolicyId() != null) {
            matchedPolicies.add(policyResult.matchedPolicyId() + ":" + policyResult.matchedRuleId());
        }

        if ("DENY".equalsIgnoreCase(policyResult.decision())) {
            denials.add("Explicit policy DENY rule matched: " + policyResult.explanation());
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Explicit policy deny overrides allow. " + policyResult.explanation(), denials, durationMicros);
        }

        // 8. Deterministic Risk Engine Evaluation
        RiskAssessment riskAssessment = explainableRiskEngine.evaluateRisk(context);

        if ("CRITICAL".equalsIgnoreCase(riskAssessment.riskLevel()) || "DENY".equalsIgnoreCase(riskAssessment.recommendedDecision())) {
            denials.add("Risk Engine DENY: " + riskAssessment.explanation());
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return recordAndDeny(context, "DENY: Critical risk assessment score (" + riskAssessment.riskScore() + ").", denials, durationMicros);
        }

        // 9. Approval Requirement Determination
        boolean approvalRequirement = false;
        if (catalogOpt.isPresent() && Boolean.TRUE.equals(catalogOpt.get().getRequiresApproval())) {
            approvalRequirement = true;
        }
        if ("REQUIRE_HUMAN_APPROVAL".equalsIgnoreCase(policyResult.decision()) || "REQUIRE_APPROVAL".equalsIgnoreCase(riskAssessment.recommendedDecision())) {
            approvalRequirement = true;
        }

        String finalDecision = approvalRequirement ? "REQUIRE_APPROVAL" : "ALLOW";
        String explanation = approvalRequirement
                ? "Action requires Human-in-the-Loop approval due to capability sensitivity or policy threshold."
                : "Action authorized under active dynamic capability grant.";

        // 9. Consume Grant Invocation Counter
        grant.setCurrentInvocations(grant.getCurrentInvocations() + 1);
        dynamicCapabilityGrantRepository.save(grant);

        long durationMicros = (System.nanoTime() - startTime) / 1000;

        // 10. Record Cryptographic Audit Ledger Entry
        auditLedgerService.recordAuditEntry(
                context.agentId(), context.userId(), context.taskId(),
                context.capabilityName(), context.action(), finalDecision, 0.0,
                Map.of("explanation", explanation, "matchedCapabilities", matchedCapabilities));

        log.info("Authorization Decision: [{}] for agent {} on capability {} for task {}",
                finalDecision, context.agentId(), context.capabilityName(), context.taskId());

        return new AuthorizationResult(
                finalDecision, matchedPolicies, matchedCapabilities, List.of(), constraints, List.of(),
                approvalRequirement, explanation, durationMicros);
    }

    private AuthorizationResult recordAndDeny(AuthorizationContext context, String explanation, List<String> denials, long durationMicros) {
        auditLedgerService.recordAuditEntry(
                context.agentId(), context.userId(), context.taskId(),
                context.capabilityName(), context.action(), "DENY", 1.0,
                Map.of("explanation", explanation, "denials", denials));
        return AuthorizationResult.deny(explanation, denials, durationMicros);
    }
}
