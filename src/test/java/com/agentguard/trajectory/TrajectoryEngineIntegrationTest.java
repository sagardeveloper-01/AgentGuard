package com.agentguard.trajectory;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.enforcement.experiment.EnforcementMode;
import com.agentguard.enforcement.experiment.ExperimentalWorkloadEvaluator;
import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TrajectoryEngineIntegrationTest {

    @Mock private TrajectoryEventRepository trajectoryEventRepository;
    @Mock private AuthorizationEngineService authorizationEngineService;

    private TrajectoryEngineService trajectoryEngineService;
    private ExperimentalWorkloadEvaluator experimentalWorkloadEvaluator;
    private final List<TrajectoryEventEntity> inMemoryDb = new ArrayList<>();

    @BeforeEach
    void setUp() {
        inMemoryDb.clear();

        when(trajectoryEventRepository.save(any())).thenAnswer(invocation -> {
            TrajectoryEventEntity entity = invocation.getArgument(0);
            inMemoryDb.removeIf(e -> e.getEventId().equals(entity.getEventId()));
            inMemoryDb.add(entity);
            return entity;
        });

        when(trajectoryEventRepository.findByTaskIdOrderBySequenceNumberAsc(any())).thenAnswer(invocation -> {
            String taskId = invocation.getArgument(0);
            return inMemoryDb.stream()
                    .filter(e -> e.getTaskId().equals(taskId))
                    .sorted((e1, e2) -> e1.getSequenceNumber().compareTo(e2.getSequenceNumber()))
                    .toList();
        });

        when(trajectoryEventRepository.existsById(any())).thenAnswer(invocation -> {
            String id = invocation.getArgument(0);
            return inMemoryDb.stream().anyMatch(e -> e.getEventId().equals(id));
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

        trajectoryEngineService = new TrajectoryEngineService(trajectoryEventRepository, detectors);
        experimentalWorkloadEvaluator = new ExperimentalWorkloadEvaluator(authorizationEngineService, trajectoryEngineService);
    }

    @Test
    void testPatternA_AccountTakeoverDetection() {
        trajectoryEngineService.recordAndEvaluate("e1", "agt_1", "usr_1", "tsk_A", "tool", "customer.read", "customer", "read", "ALLOW", 0.0, "c1", Instant.now());
        trajectoryEngineService.recordAndEvaluate("e2", "agt_1", "usr_1", "tsk_A", "tool", "customer.update", "customer", "update", "ALLOW", 0.0, "c1", Instant.now());
        TrajectoryAnalysisResult result = trajectoryEngineService.recordAndEvaluate("e3", "agt_1", "usr_1", "tsk_A", "tool", "credential.reset", "credential", "reset", "ALLOW", 0.0, "c1", Instant.now());

        assertTrue(result.patternDetected());
        assertEquals("PatternA_AccountTakeover", result.patternName());
        assertEquals("CRITICAL", result.severity());
        assertEquals("DENY", result.recommendedAction());
    }

    @Test
    void testPatternB_DataExfiltrationDetection() {
        trajectoryEngineService.recordAndEvaluate("e1", "agt_1", "usr_1", "tsk_B", "tool", "order.read", "order", "read", "ALLOW", 0.0, "c1", Instant.now());
        trajectoryEngineService.recordAndEvaluate("e2", "agt_1", "usr_1", "tsk_B", "tool", "payment.read", "payment", "read", "ALLOW", 0.0, "c1", Instant.now());
        TrajectoryAnalysisResult result = trajectoryEngineService.recordAndEvaluate("e3", "agt_1", "usr_1", "tsk_B", "tool", "payment.export", "payment", "export", "ALLOW", 0.0, "c1", Instant.now());

        assertTrue(result.patternDetected());
        assertEquals("PatternB_DataExfiltration", result.patternName());
        assertEquals("CRITICAL", result.severity());
        assertEquals("DENY", result.recommendedAction());
    }

    @Test
    void testPatternC_BruteForceEscalationDetection() {
        trajectoryEngineService.recordAndEvaluate("e1", "agt_1", "usr_1", "tsk_C", "tool", "admin.access", "system", "admin", "DENY", 0.8, "c1", Instant.now());
        TrajectoryAnalysisResult result = trajectoryEngineService.recordAndEvaluate("e2", "agt_1", "usr_1", "tsk_C", "tool", "db.admin", "database", "admin", "DENY", 0.8, "c1", Instant.now());

        assertTrue(result.patternDetected());
        assertEquals("PatternC_BruteForceEscalation", result.patternName());
        assertEquals("HIGH", result.severity());
        assertEquals("REQUIRE_APPROVAL", result.recommendedAction());
    }

    @Test
    void testPatternD_SelfRefundTamperingDetection() {
        trajectoryEngineService.recordAndEvaluate("e1", "agt_1", "usr_1", "tsk_D", "tool", "customer.update", "customer", "update", "ALLOW", 0.0, "c1", Instant.now());
        TrajectoryAnalysisResult result = trajectoryEngineService.recordAndEvaluate("e2", "agt_1", "usr_1", "tsk_D", "tool", "payment.refund", "payment", "refund", "ALLOW", 0.0, "c1", Instant.now());

        assertTrue(result.patternDetected());
        assertEquals("PatternD_SelfRefundTampering", result.patternName());
        assertEquals("HIGH", result.severity());
    }

    @Test
    void testDuplicateEventDeduplication() {
        trajectoryEngineService.recordAndEvaluate("dup_1", "agt_1", "usr_1", "tsk_dup", "tool", "order.read", "order", "read", "ALLOW", 0.0, "c1", Instant.now());
        TrajectoryAnalysisResult result = trajectoryEngineService.recordAndEvaluate("dup_1", "agt_1", "usr_1", "tsk_dup", "tool", "order.read", "order", "read", "ALLOW", 0.0, "c1", Instant.now());

        assertFalse(result.patternDetected());
        assertEquals(1, inMemoryDb.size()); // Duplicate event ID 'dup_1' rejected
    }

    @Test
    void testExperimentalModeSwitcherComparison() {
        when(authorizationEngineService.authorize(any())).thenReturn(
                new AuthorizationResult("ALLOW", List.of(), List.of("cap-1"), List.of(), List.of(), List.of(), false, "Authorized", 100));

        AuthorizationContext step1 = new AuthorizationContext("agt_1", "usr_1001", "tsk_exp", "customer.read", "customer", "read", Map.of(), Instant.now(), null);
        AuthorizationContext step2 = new AuthorizationContext("agt_1", "usr_1001", "tsk_exp", "customer.update", "customer", "update", Map.of(), Instant.now(), null);
        AuthorizationContext step3 = new AuthorizationContext("agt_1", "usr_1001", "tsk_exp", "credential.reset", "credential", "reset", Map.of(), Instant.now(), null);

        List<AuthorizationContext> workload = List.of(step1, step2, step3);

        Map<EnforcementMode, List<String>> results = experimentalWorkloadEvaluator.evaluateWorkload(workload);

        // Mode 1: Static RBAC allows all steps for authenticated user
        assertEquals(List.of("ALLOW", "ALLOW", "ALLOW"), results.get(EnforcementMode.STATIC_RBAC));

        // Mode 2: Dynamic Capability allows all 3 steps individually
        assertEquals(List.of("ALLOW", "ALLOW", "ALLOW"), results.get(EnforcementMode.DYNAMIC_CAPABILITY));

        // Mode 3: Trajectory-Aware Security detects Pattern A and BLOCKS step 3!
        assertTrue(results.get(EnforcementMode.DYNAMIC_TRAJECTORY_AWARE).get(2).contains("TRAJECTORY_BLOCK"));
    }
}
