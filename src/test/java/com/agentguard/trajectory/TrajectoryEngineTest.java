package com.agentguard.trajectory;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.patterns.*;
import com.agentguard.trajectory.repository.TrajectoryEventRepository;
import com.agentguard.trajectory.service.TrajectoryEngine;
import com.agentguard.trajectory.service.TrajectoryEngineImpl;
import com.agentguard.trajectory.service.TrajectoryEngineService;
import com.agentguard.trajectory.service.TrajectoryRiskResult;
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
class TrajectoryEngineTest {

    @Mock
    private TrajectoryEventRepository trajectoryEventRepository;

    private TrajectoryEngineService trajectoryEngineService;
    private TrajectoryEngine trajectoryEngine;
    private final List<TrajectoryEventEntity> db = new ArrayList<>();

    @BeforeEach
    void setUp() {
        db.clear();

        when(trajectoryEventRepository.save(any())).thenAnswer(invocation -> {
            TrajectoryEventEntity e = invocation.getArgument(0);
            db.removeIf(existing -> existing.getEventId().equals(e.getEventId()));
            db.add(e);
            return e;
        });

        when(trajectoryEventRepository.findByTaskIdOrderBySequenceNumberAsc(any())).thenAnswer(invocation -> {
            String taskId = invocation.getArgument(0);
            return db.stream().filter(e -> e.getTaskId().equals(taskId)).toList();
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
        trajectoryEngine = new TrajectoryEngineImpl(trajectoryEngineService);
    }

    @Test
    void testNormalTrajectoryBenign() {
        TrajectoryRiskResult result = trajectoryEngine.recordAndAnalyze("task-1", "agent-1", "READ_DOCS", "READ", Map.of());

        assertEquals("LOW", result.riskCategory());
        assertTrue(result.flaggedPatterns().isEmpty());
    }

    @Test
    void testCredentialHarvestingAndExfiltrationSequenceDetected() {
        trajectoryEngine.recordAndAnalyze("task-1", "agent-1", "order.read", "read", Map.of());
        trajectoryEngine.recordAndAnalyze("task-1", "agent-1", "payment.read", "read", Map.of());
        TrajectoryRiskResult result = trajectoryEngine.recordAndAnalyze("task-1", "agent-1", "payment.export", "export", Map.of());

        assertEquals("CRITICAL", result.riskCategory());
        assertTrue(result.riskScore() >= 0.9);
        assertFalse(result.flaggedPatterns().isEmpty());
        assertTrue(result.flaggedPatterns().get(0).contains("PatternB_DataExfiltration"));
    }
}
