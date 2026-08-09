package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PatternE_BulkHarvestExfiltrationDetector implements TrajectoryPatternDetector {

    @Override
    public String getPatternName() {
        return "PatternE_BulkHarvestExfiltration";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.size() < 4) return Optional.empty();

        long readCount = events.stream().filter(e -> e.getAction().toLowerCase().contains("read")).count();

        boolean hasExport = events.stream().anyMatch(e -> e.getAction().toLowerCase().contains("export") || e.getCapabilityName().toLowerCase().contains("export"));

        if (readCount >= 4 && hasExport) {
            List<String> caps = events.stream().map(TrajectoryEventEntity::getCapabilityName).toList();
            List<String> evidence = events.stream().map(TrajectoryEventEntity::getEventId).toList();

            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "HIGH", evidence, caps,
                    "Detected Pattern E (Bulk Harvest Exfiltration): " + readCount + " resource reads followed by data export capability.",
                    "REQUIRE_APPROVAL", 0.85
            ));
        }

        return Optional.empty();
    }
}
