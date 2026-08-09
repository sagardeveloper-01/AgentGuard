package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PatternC_BruteForceEscalationDetector implements TrajectoryPatternDetector {

    @Override
    public String getPatternName() {
        return "PatternC_BruteForceEscalation";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.isEmpty()) return Optional.empty();

        long denyCount = events.stream().filter(e -> "DENY".equalsIgnoreCase(e.getDecision())).count();

        if (denyCount >= 2) {
            List<String> evidence = events.stream()
                    .filter(e -> "DENY".equalsIgnoreCase(e.getDecision()))
                    .map(TrajectoryEventEntity::getEventId)
                    .toList();

            List<String> caps = events.stream().map(TrajectoryEventEntity::getCapabilityName).toList();

            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "HIGH", evidence, caps,
                    "Detected Pattern C (Brute Force / Escalation): Multiple DENY authorization decisions in trajectory (" + denyCount + ").",
                    "REQUIRE_APPROVAL", 0.75
            ));
        }

        return Optional.empty();
    }
}
