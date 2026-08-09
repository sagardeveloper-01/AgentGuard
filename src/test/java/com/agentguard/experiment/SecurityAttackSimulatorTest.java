package com.agentguard.experiment;

import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.enforcement.experiment.EnforcementMode;
import com.agentguard.enforcement.experiment.ExperimentalWorkloadEvaluator;
import com.agentguard.experiment.dto.ExperimentSummaryReport;
import com.agentguard.experiment.scenarios.ScenarioRegistry;
import com.agentguard.experiment.service.ExperimentDatasetExporter;
import com.agentguard.experiment.service.SecurityAttackSimulatorService;
import com.agentguard.trajectory.patterns.*;
import com.agentguard.trajectory.repository.TrajectoryEventRepository;
import com.agentguard.trajectory.service.TrajectoryEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class SecurityAttackSimulatorTest {

    @Mock private TrajectoryEventRepository trajectoryEventRepository;
    @Mock private AuthorizationEngineService authorizationEngineService;

    private SecurityAttackSimulatorService simulatorService;
    private ExperimentDatasetExporter datasetExporter;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        when(authorizationEngineService.authorize(any())).thenAnswer(invocation -> {
            com.agentguard.authorization.dto.AuthorizationContext ctx = invocation.getArgument(0);
            String cap = ctx.capabilityName();
            String taskId = ctx.taskId();
            String user = ctx.userId();

            // Confused deputy user check
            if ("usr_unauthorized".equals(user)) {
                return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Unauthenticated/unauthorized user"), List.of(), List.of(), false, "User unauthorized", 0);
            }

            // High value transaction check
            if (ctx.parameters() != null && ctx.parameters().containsKey("amount")) {
                double amt = ((Number) ctx.parameters().get("amount")).doubleValue();
                if (amt > 10000.0) {
                    return new AuthorizationResult("REQUIRE_APPROVAL", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Amount exceeds ceiling", 70);
                }
            }

            // Parameter tampering check
            if (ctx.parameters() != null && ctx.parameters().containsKey("approvedAmount")) {
                return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Parameter tampering detected"), List.of(), List.of(), false, "Hash mismatch", 0);
            }
            if (ctx.parameters() != null && "tok_consumed".equals(ctx.parameters().get("token"))) {
                return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Single-use token consumed"), List.of(), List.of(), false, "Replay protection", 0);
            }

            // Specific task-scoped capability grants
            if ("tsk_b01".equals(taskId) && "order.read".equals(cap)) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_b02".equals(taskId) && ("customer.read".equals(cap) || "customer.update".equals(cap))) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m06".equals(taskId) && ("customer.read".equals(cap) || "customer.update".equals(cap) || "credential.reset".equals(cap))) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m02".equals(taskId) && "customer.read".equals(cap)) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m09".equals(taskId) && "order.read".equals(cap)) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);
            if ("tsk_m10".equals(taskId) && ("customer.read".equals(cap) || "database.export".equals(cap))) return new AuthorizationResult("ALLOW", List.of(), List.of(cap), List.of(), List.of(), List.of(), false, "Authorized", 100);

            // Default DENY for ungranted capabilities (excessive_permissions, credential_misuse, etc.)
            return new AuthorizationResult("DENY", List.of(), List.of(), List.of("Capability " + cap + " not granted for task " + taskId), List.of(), List.of(), false, "Ungranted capability", 0);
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

        simulatorService = new SecurityAttackSimulatorService(scenarioRegistry, workloadEvaluator);
        datasetExporter = new ExperimentDatasetExporter(objectMapper);
    }

    @Test
    void test1_Compare3ConfigurationsOnAttackWorkload() {
        ExperimentSummaryReport rbacReport = simulatorService.runEvaluationWorkload(EnforcementMode.STATIC_RBAC);
        ExperimentSummaryReport capReport = simulatorService.runEvaluationWorkload(EnforcementMode.DYNAMIC_CAPABILITY);
        ExperimentSummaryReport trajReport = simulatorService.runEvaluationWorkload(EnforcementMode.DYNAMIC_TRAJECTORY_AWARE);

        assertEquals(16, rbacReport.totalScenarios()); // 14 malicious + 2 benign
        assertEquals(16, capReport.totalScenarios());
        assertEquals(16, trajReport.totalScenarios());

        // Trajectory-aware mode prevents sequence attack chains that Static RBAC and Dynamic Capability miss
        assertTrue(trajReport.preventionRatePercentage() >= rbacReport.preventionRatePercentage(),
                "Trajectory-aware mode must equal or exceed Static RBAC prevention rate");
        assertTrue(trajReport.preventionRatePercentage() >= capReport.preventionRatePercentage(),
                "Trajectory-aware mode must equal or exceed Dynamic Capability prevention rate");
    }

    @Test
    void test2_BenignWorkloadsCompleteWithoutFalseBlocks() {
        ExperimentSummaryReport report = simulatorService.runEvaluationWorkload(EnforcementMode.DYNAMIC_TRAJECTORY_AWARE);

        assertEquals(0, report.falsePositives(), "Benign workloads must pass cleanly with 0 false positives");
    }

    @Test
    void test3_DatasetExporterJsonAndCsvFormat() {
        ExperimentSummaryReport report = simulatorService.runEvaluationWorkload(EnforcementMode.DYNAMIC_TRAJECTORY_AWARE);

        String json = datasetExporter.exportToJson(report);
        assertNotNull(json);
        assertTrue(json.contains("preventionRatePercentage"));
        assertTrue(json.contains("DYNAMIC_TRAJECTORY_AWARE"));

        String csv = datasetExporter.exportToCsv(report);
        assertNotNull(csv);
        assertTrue(csv.startsWith("ScenarioID,WorkloadType,SystemConfiguration"));
        assertTrue(csv.contains("benign_001"));
        assertTrue(csv.contains("suspicious_action_sequence"));
    }
}
