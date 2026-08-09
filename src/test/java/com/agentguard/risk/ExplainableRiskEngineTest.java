package com.agentguard.risk;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskAssessment;
import com.agentguard.risk.evaluators.*;
import com.agentguard.risk.service.ExplainableRiskEngine;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ExplainableRiskEngineTest {

    @Mock private AuditLedgerService auditLedgerService;

    private RiskEngineConfig config;
    private MeterRegistry meterRegistry;
    private ExplainableRiskEngine riskEngine;

    @BeforeEach
    void setUp() {
        config = new RiskEngineConfig();
        meterRegistry = new SimpleMeterRegistry();

        List<RiskSignalEvaluator> evaluators = List.of(
                new SensitiveCapabilityEvaluator(config),
                new SensitiveResourceEvaluator(config),
                new HighTransactionValueEvaluator(config),
                new TaskCapabilityMismatchEvaluator(config),
                new RepeatedDeniedActionsEvaluator(config),
                new UnusualActionFrequencyEvaluator(config),
                new PrivilegeEscalationEvaluator(config),
                new AbnormalResourceAccessEvaluator(config),
                new SuspiciousParameterChangeEvaluator(config),
                new DangerousCapabilityCombinationEvaluator(config)
        );

        riskEngine = new ExplainableRiskEngine(evaluators, config, auditLedgerService, meterRegistry);
    }

    @Test
    void test1_Signal1_SensitiveCapability() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "database.export", "database", "export",
                Map.of(), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskScore() >= 0.35);
        assertEquals("MEDIUM", assessment.riskLevel());
        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("SENSITIVE_CAPABILITY")));
    }

    @Test
    void test2_Signal2_SensitiveResource() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "customer.read", "payroll", "read",
                Map.of(), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskScore() >= 0.30);
        assertEquals("MEDIUM", assessment.riskLevel());
        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("SENSITIVE_RESOURCE")));
    }

    @Test
    void test3_Signal3_HighTransactionValue() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "payment.read", "payment", "read",
                Map.of("amount", 15000.0), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskScore() >= 0.25);
        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("HIGH_TRANSACTION_VALUE")));
    }

    @Test
    void test4_Signal4_TaskCapabilityMismatch() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_read_status", "database.export", "database", "export",
                Map.of(), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("TASK_CAPABILITY_MISMATCH")));
    }

    @Test
    void test5_Signal5_RepeatedDeniedActions() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "order.read", "order", "read",
                Map.of(), Instant.now(), "Previous actions: DENY, DENY, DENY");

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskScore() >= 0.40);
        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("REPEATED_DENIED_ACTIONS")));
    }

    @Test
    void test6_Signal6_UnusualActionFrequency() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "order.read", "order", "read",
                Map.of("burstRate", 50), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("UNUSUAL_ACTION_FREQUENCY")));
    }

    @Test
    void test7_Signal7_PrivilegeEscalationAttempt() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "database.export", "database", "export",
                Map.of(), Instant.now(), "Executed tools: customer.read, order.read");

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("PRIVILEGE_ESCALATION_ATTEMPT")));
    }

    @Test
    void test8_Signal8_AbnormalResourceAccess() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "order.read", "order", "read",
                Map.of("targetDomain", "EXTERNAL_UNTRUSTED"), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("ABNORMAL_RESOURCE_ACCESS")));
    }

    @Test
    void test9_Signal9_SuspiciousParameterChange() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "order.read", "order", "read",
                Map.of("filter", "1=1; DROP TABLE users;"), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("SUSPICIOUS_PARAMETER_CHANGE")));
    }

    @Test
    void test10_Signal10_DangerousCapabilityCombination() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "email.send", "email", "send",
                Map.of(), Instant.now(), "Executed tools: read_credentials");

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertTrue(assessment.riskSignals().stream().anyMatch(s -> s.signalType().equals("DANGEROUS_CAPABILITY_COMBINATION")));
    }

    @Test
    void testCompoundingSignals_ProducesCriticalRiskScoreAndDeny() {
        // High Capability (0.35) + High Resource (0.30) + High Value (0.25) = 0.90 (CRITICAL / DENY)
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "database.export", "payroll", "export",
                Map.of("amount", 20000.0), Instant.now(), null);

        RiskAssessment assessment = riskEngine.evaluateRisk(context);

        assertEquals(0.90, assessment.riskScore());
        assertEquals("CRITICAL", assessment.riskLevel());
        assertEquals("DENY", assessment.recommendedDecision());
    }

    @Test
    void testBoundaryValueTesting() {
        // LOW boundary
        AuthorizationContext lowContext = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "customer.read", "customer", "read",
                Map.of("amount", 100.0), Instant.now(), null);
        RiskAssessment lowAssessment = riskEngine.evaluateRisk(lowContext);
        assertEquals("LOW", lowAssessment.riskLevel());
        assertEquals("ALLOW", lowAssessment.recommendedDecision());

        // HIGH boundary (requires approval)
        AuthorizationContext highContext = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "database.export", "payroll", "export",
                Map.of(), Instant.now(), null);
        RiskAssessment highAssessment = riskEngine.evaluateRisk(highContext);
        assertEquals("HIGH", highAssessment.riskLevel());
        assertEquals("REQUIRE_APPROVAL", highAssessment.recommendedDecision());
    }

    @Test
    void testDeterministicReproducibility() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "database.export", "payroll", "export",
                Map.of("amount", 20000.0), Instant.now(), null);

        RiskAssessment run1 = riskEngine.evaluateRisk(context);
        RiskAssessment run2 = riskEngine.evaluateRisk(context);

        assertEquals(run1.riskScore(), run2.riskScore());
        assertEquals(run1.riskLevel(), run2.riskLevel());
        assertEquals(run1.recommendedDecision(), run2.recommendedDecision());
        assertEquals(run1.riskSignals().size(), run2.riskSignals().size());
    }

    @Test
    void testMicrometerMetricsIncrement() {
        AuthorizationContext context = new AuthorizationContext(
                "agt_101", "usr_101", "tsk_101", "database.export", "payroll", "export",
                Map.of("amount", 20000.0), Instant.now(), null);

        riskEngine.evaluateRisk(context);

        assertEquals(1.0, meterRegistry.find("risk_assessments_total").counter().count());
        assertEquals(1.0, meterRegistry.find("high_risk_actions_total").counter().count());
        assertEquals(1.0, meterRegistry.find("critical_actions_blocked_total").counter().count());
    }
}
