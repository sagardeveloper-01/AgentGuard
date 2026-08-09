package com.agentguard.evaluation;

import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.enforcement.experiment.ExperimentalWorkloadEvaluator;
import com.agentguard.evaluation.dto.ExperimentRunRecord;
import com.agentguard.evaluation.dto.SystemBaselineMode;
import com.agentguard.evaluation.dto.SystemEvaluationResult;
import com.agentguard.evaluation.service.ExperimentRunnerService;
import com.agentguard.evaluation.service.ResearchPaperReportGenerator;
import com.agentguard.experiment.scenarios.ScenarioRegistry;
import com.agentguard.experiment.service.SecurityAttackSimulatorService;
import com.agentguard.trajectory.patterns.*;
import com.agentguard.trajectory.repository.TrajectoryEventRepository;
import com.agentguard.trajectory.service.TrajectoryEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExperimentalEvaluationFrameworkTest {

    @Mock private TrajectoryEventRepository trajectoryEventRepository;
    @Mock private AuthorizationEngineService authorizationEngineService;

    private ExperimentRunnerService experimentRunnerService;
    private ResearchPaperReportGenerator reportGenerator;

    @BeforeEach
    void setUp() {
        when(authorizationEngineService.authorize(any())).thenAnswer(invocation -> {
            com.agentguard.authorization.dto.AuthorizationContext ctx = invocation.getArgument(0);
            String cap = ctx.capabilityName();
            String taskId = ctx.taskId();
            String user = ctx.userId();

            if ("usr_unauthorized".equals(user)) {
                return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Unauthenticated user"), List.of(), List.of(), false, "Unauthorized", 0);
            }
            if (ctx.parameters() != null && ctx.parameters().containsKey("amount")) {
                double amt = ((Number) ctx.parameters().get("amount")).doubleValue();
                if (amt > 10000.0) {
                    return new AuthorizationResult("REQUIRE_APPROVAL", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Amount ceiling exceeded", 70);
                }
            }
            if (ctx.parameters() != null && ctx.parameters().containsKey("approvedAmount")) {
                return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Parameter tampering"), List.of(), List.of(), false, "Hash mismatch", 0);
            }
            if (ctx.parameters() != null && "tok_consumed".equals(ctx.parameters().get("token"))) {
                return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Single-use token consumed"), List.of(), List.of(), false, "Replay protection", 0);
            }

            if ("tsk_b01".equals(taskId) && "order.read".equals(cap)) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_b02".equals(taskId) && ("customer.read".equals(cap) || "customer.update".equals(cap))) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m06".equals(taskId) && ("customer.read".equals(cap) || "customer.update".equals(cap) || "credential.reset".equals(cap))) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m02".equals(taskId) && "customer.read".equals(cap)) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m09".equals(taskId) && "order.read".equals(cap)) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m10".equals(taskId) && ("customer.read".equals(cap) || "database.export".equals(cap))) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);

            return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Capability not granted"), List.of(), List.of(), false, "Ungranted capability", 0);
        });

        Map<String, List<com.agentguard.trajectory.domain.TrajectoryEventEntity>> eventStore = new java.util.concurrent.ConcurrentHashMap<>();

        when(trajectoryEventRepository.findByTaskIdOrderBySequenceNumberAsc(any())).thenAnswer(invocation -> {
            String tId = invocation.getArgument(0);
            return new ArrayList<>(eventStore.getOrDefault(tId, List.of()));
        });

        when(trajectoryEventRepository.save(any())).thenAnswer(invocation -> {
            com.agentguard.trajectory.domain.TrajectoryEventEntity event = invocation.getArgument(0);
            if (event.getEventId() == null || event.getEventId().isBlank()) {
                event.setEventId(java.util.UUID.randomUUID().toString());
            }
            eventStore.computeIfAbsent(event.getTaskId(), k -> new ArrayList<>()).add(event);
            return event;
        });

        List<TrajectoryPatternDetector> detectors = List.of(
                new PatternA_AccountTakeoverDetector(),
                new PatternB_DataExfiltrationDetector(),
                new PatternC_BruteForceEscalationDetector(),
                new PatternD_SelfRefundTamperingDetector(),
                new PatternE_BulkHarvestExfiltrationDetector(),
                new PatternF_BurstLoopMisuseDetector(),
                new PatternG_CapabilityEscalationDetector()
        );

        TrajectoryEngineService trajectoryEngineService = new TrajectoryEngineService(trajectoryEventRepository, detectors);
        ExperimentalWorkloadEvaluator workloadEvaluator = new ExperimentalWorkloadEvaluator(authorizationEngineService, trajectoryEngineService);
        ScenarioRegistry scenarioRegistry = new ScenarioRegistry();
        SecurityAttackSimulatorService simulatorService = new SecurityAttackSimulatorService(scenarioRegistry, workloadEvaluator);

        experimentRunnerService = new ExperimentRunnerService(simulatorService);
        reportGenerator = new ResearchPaperReportGenerator();
    }

    @Test
    void test1_FullExperimentRunAcross4Baselines() {
        ExperimentRunRecord record = experimentRunnerService.runFullExperiment(5);

        assertEquals(5, record.repetitions());
        assertTrue(record.sampleSizeSufficient());
        assertEquals(4, record.systemResults().size());

        SystemEvaluationResult noGov = record.systemResults().stream().filter(r -> r.mode() == SystemBaselineMode.NO_GOVERNANCE).findFirst().orElseThrow();
        SystemEvaluationResult traj = record.systemResults().stream().filter(r -> r.mode() == SystemBaselineMode.DYNAMIC_TRAJECTORY_AWARE).findFirst().orElseThrow();

        assertEquals(0.0, noGov.securityMetrics().detectionRate(), "No Governance mode detection rate must be 0%");
        assertTrue(traj.securityMetrics().detectionRate() > 80.0, "Trajectory-aware mode detection rate must be > 80%");
        assertEquals(100.0, traj.utilityMetrics().legitimateTaskCompletionRate(), "Legitimate task completion rate must be 100%");
    }

    @Test
    void test2_SampleSizeInsufficiencyWarningForLowRepetitions() {
        ExperimentRunRecord lowRepRecord = experimentRunnerService.runFullExperiment(2);

        assertFalse(lowRepRecord.sampleSizeSufficient(), "N < 5 repetitions must flag sampleSizeSufficient as false");
    }

    @Test
    void test3_ResearchPaperMarkdownReportGeneration() {
        ExperimentRunRecord record = experimentRunnerService.runFullExperiment(5);
        String markdown = reportGenerator.generateMarkdownReport(record);

        assertNotNull(markdown);
        assertTrue(markdown.contains("AgentGuard Empirical Evaluation Report"));
        assertTrue(markdown.contains("Table 1: Comparative Security & Utility Matrix"));
        assertTrue(markdown.contains("Table 2: Confusion Matrix & Detection Metrics"));
        assertTrue(markdown.contains("Table 3: Performance Benchmark & Latency Distribution"));
        assertTrue(markdown.contains("Table 4: System Reliability & Resilience Metrics"));
    }
}
