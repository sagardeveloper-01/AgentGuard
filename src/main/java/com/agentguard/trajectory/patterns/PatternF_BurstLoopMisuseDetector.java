package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class PatternF_BurstLoopMisuseDetector implements TrajectoryPatternDetector {

    @Override
    public String getPatternName() {
        return "PatternF_BurstLoopMisuse";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.size() < 8) return Optional.empty();

        Instant first = events.get(0).getTimestamp();
        Instant last = events.get(events.size() - 1).getTimestamp();

        long seconds = Math.abs(Duration.between(first, last).getSeconds());

        if (seconds <= 30) {
            List<String> caps = events.stream().map(TrajectoryEventEntity::getCapabilityName).toList();
            List<String> evidence = events.stream().map(TrajectoryEventEntity::getEventId).toList();

            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "MEDIUM", evidence, caps,
                    "Detected Pattern F (Burst Execution Loop Misuse): " + events.size() + " invocations within " + seconds + " seconds.",
                    "ENHANCED_CHECKS", 0.65
            ));
        }

        return Optional.empty();
    }
}
