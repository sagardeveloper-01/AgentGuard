package com.agentguard.trajectory.service;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import com.agentguard.trajectory.patterns.TrajectoryPatternDetector;
import com.agentguard.trajectory.repository.TrajectoryEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class TrajectoryEngineService {

    private static final Logger log = LoggerFactory.getLogger(TrajectoryEngineService.class);

    private final TrajectoryEventRepository trajectoryEventRepository;
    private final List<TrajectoryPatternDetector> patternDetectors;

    public TrajectoryEngineService(TrajectoryEventRepository trajectoryEventRepository,
                                  List<TrajectoryPatternDetector> patternDetectors) {
        this.trajectoryEventRepository = trajectoryEventRepository;
        this.patternDetectors = patternDetectors;
    }

    @Transactional
    public TrajectoryAnalysisResult recordAndEvaluate(
            String eventId, String agentId, String userId, String taskId,
            String toolId, String capabilityName, String resource, String action,
            String decision, double isolatedRiskScore, String correlationId, Instant timestamp) {

        // 1. Duplicate Event Protection (Deduplication)
        if (eventId != null && trajectoryEventRepository.existsById(eventId)) {
            log.info("Deduplicated duplicate trajectory event ID: {}", eventId);
            return evaluateTaskTrajectory(taskId);
        }

        // 2. Fetch existing history for sequence numbering
        List<TrajectoryEventEntity> existingHistory = trajectoryEventRepository.findByTaskIdOrderBySequenceNumberAsc(taskId);
        int nextSeq = existingHistory.size() + 1;

        String safeEventId = (eventId != null && !eventId.isBlank()) ? eventId : "evt_" + UUID.randomUUID().toString().substring(0, 8);

        TrajectoryEventEntity newEvent = TrajectoryEventEntity.builder()
                .eventId(safeEventId)
                .sequenceNumber(nextSeq)
                .agentId(agentId)
                .userId(userId)
                .taskId(taskId)
                .toolId(toolId)
                .capabilityName(capabilityName)
                .resource(resource)
                .action(action)
                .decision(decision)
                .riskScore(isolatedRiskScore)
                .correlationId(correlationId)
                .timestamp(timestamp != null ? timestamp : Instant.now())
                .build();

        trajectoryEventRepository.save(newEvent);

        // Re-fetch sorted trajectory history (ensuring out-of-order event sorting)
        List<TrajectoryEventEntity> fullHistory = new ArrayList<>(existingHistory);
        fullHistory.add(newEvent);
        fullHistory.sort(Comparator.comparing(TrajectoryEventEntity::getSequenceNumber)
                .thenComparing(TrajectoryEventEntity::getTimestamp));

        return evaluatePatternDetectors(fullHistory, isolatedRiskScore);
    }

    @Transactional(readOnly = true)
    public TrajectoryAnalysisResult evaluateTaskTrajectory(String taskId) {
        List<TrajectoryEventEntity> history = trajectoryEventRepository.findByTaskIdOrderBySequenceNumberAsc(taskId);
        if (history.isEmpty()) {
            return TrajectoryAnalysisResult.none(0.0);
        }
        double latestIsolatedRisk = history.get(history.size() - 1).getRiskScore();
        return evaluatePatternDetectors(history, latestIsolatedRisk);
    }

    private TrajectoryAnalysisResult evaluatePatternDetectors(List<TrajectoryEventEntity> history, double isolatedRiskScore) {
        double maxPatternScore = 0.0;
        Optional<TrajectoryAnalysisResult> highestSeverityResult = Optional.empty();

        for (TrajectoryPatternDetector detector : patternDetectors) {
            Optional<TrajectoryAnalysisResult> detectionOpt = detector.detect(history);
            if (detectionOpt.isPresent()) {
                TrajectoryAnalysisResult result = detectionOpt.get();
                if (result.cumulativeRiskScore() > maxPatternScore) {
                    maxPatternScore = result.cumulativeRiskScore();
                    highestSeverityResult = Optional.of(result);
                }
            }
        }

        if (highestSeverityResult.isPresent()) {
            TrajectoryAnalysisResult detected = highestSeverityResult.get();
            log.warn("Trajectory Engine Alert: Detected {} on task {} (cumulative risk: {})",
                    detected.patternName(), history.get(0).getTaskId(), detected.cumulativeRiskScore());
            return detected;
        }

        double cumulativeRisk = Math.min(1.0, isolatedRiskScore + (history.size() * 0.02));
        return TrajectoryAnalysisResult.none(cumulativeRisk);
    }
}
