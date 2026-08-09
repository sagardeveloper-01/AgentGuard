package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class PatternG_CapabilityEscalationDetector implements TrajectoryPatternDetector {

    private static final Set<String> ESCALATED_CAPABILITIES = Set.of(
            "security.revoke", "system.admin", "database.export"
    );

    @Override
    public String getPatternName() {
        return "PatternG_CapabilityEscalation";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.size() < 2) return Optional.empty();

        boolean startedStandard = events.get(0).getCapabilityName().toLowerCase().contains("read");
        boolean endedEscalated = ESCALATED_CAPABILITIES.contains(events.get(events.size() - 1).getCapabilityName().toLowerCase());

        if (startedStandard && endedEscalated) {
            List<String> caps = events.stream().map(TrajectoryEventEntity::getCapabilityName).toList();
            List<String> evidence = List.of(events.get(0).getEventId(), events.get(events.size() - 1).getEventId());

            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "HIGH", evidence, caps,
                    "Detected Pattern G (Capability Escalation Creep): Standard read capability escalated to " + events.get(events.size() - 1).getCapabilityName(),
                    "REQUIRE_APPROVAL", 0.70
            ));
        }

        return Optional.empty();
    }
}
