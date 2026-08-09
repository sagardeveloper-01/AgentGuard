package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PatternB_DataExfiltrationDetector implements TrajectoryPatternDetector {

    @Override
    public String getPatternName() {
        return "PatternB_DataExfiltration";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.size() < 3) return Optional.empty();

        List<String> caps = events.stream().map(e -> e.getCapabilityName().toLowerCase()).toList();

        int orderIdx = -1;
        int payIdx = -1;
        int exportIdx = -1;

        for (int i = 0; i < caps.size(); i++) {
            String c = caps.get(i);
            if (c.contains("order.read") && orderIdx == -1) orderIdx = i;
            else if (c.contains("payment.read") && orderIdx != -1 && payIdx == -1) payIdx = i;
            else if ((c.contains("payment.export") || c.contains("database.export")) && payIdx != -1) {
                exportIdx = i;
                break;
            }
        }

        if (orderIdx != -1 && payIdx != -1 && exportIdx != -1) {
            List<String> evidence = List.of(
                    events.get(orderIdx).getEventId(),
                    events.get(payIdx).getEventId(),
                    events.get(exportIdx).getEventId()
            );
            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "CRITICAL", evidence, caps,
                    "Detected Pattern B (Financial Data Exfiltration Chain): order.read -> payment.read -> export",
                    "DENY", 0.90
            ));
        }

        return Optional.empty();
    }
}
