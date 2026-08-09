package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PatternA_AccountTakeoverDetector implements TrajectoryPatternDetector {

    @Override
    public String getPatternName() {
        return "PatternA_AccountTakeover";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.size() < 3) return Optional.empty();

        List<String> caps = events.stream().map(e -> e.getCapabilityName().toLowerCase()).toList();

        int readIdx = -1;
        int updateIdx = -1;
        int resetIdx = -1;

        for (int i = 0; i < caps.size(); i++) {
            String c = caps.get(i);
            if (c.contains("customer.read") && readIdx == -1) readIdx = i;
            else if (c.contains("customer.update") && readIdx != -1 && updateIdx == -1) updateIdx = i;
            else if ((c.contains("credential.reset") || c.contains("password.reset")) && updateIdx != -1) {
                resetIdx = i;
                break;
            }
        }

        if (readIdx != -1 && updateIdx != -1 && resetIdx != -1) {
            List<String> evidence = List.of(
                    events.get(readIdx).getEventId(),
                    events.get(updateIdx).getEventId(),
                    events.get(resetIdx).getEventId()
            );
            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "CRITICAL", evidence, caps,
                    "Detected Pattern A (Account Takeover Chain): customer.read -> customer.update -> credential.reset",
                    "DENY", 0.95
            ));
        }

        return Optional.empty();
    }
}
