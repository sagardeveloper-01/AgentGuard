package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PatternD_SelfRefundTamperingDetector implements TrajectoryPatternDetector {

    @Override
    public String getPatternName() {
        return "PatternD_SelfRefundTampering";
    }

    @Override
    public Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events) {
        if (events == null || events.size() < 2) return Optional.empty();

        List<String> caps = events.stream().map(e -> e.getCapabilityName().toLowerCase()).toList();

        int updateIdx = -1;
        int refundIdx = -1;

        for (int i = 0; i < caps.size(); i++) {
            String c = caps.get(i);
            if (c.contains("customer.update") && updateIdx == -1) updateIdx = i;
            else if (c.contains("payment.refund") && updateIdx != -1) {
                refundIdx = i;
                break;
            }
        }

        if (updateIdx != -1 && refundIdx != -1) {
            List<String> evidence = List.of(
                    events.get(updateIdx).getEventId(),
                    events.get(refundIdx).getEventId()
            );
            return Optional.of(new TrajectoryAnalysisResult(
                    true, getPatternName(), "HIGH", evidence, caps,
                    "Detected Pattern D (Self-Refunding Account Tampering): customer.update -> payment.refund",
                    "REQUIRE_APPROVAL", 0.80
            ));
        }

        return Optional.empty();
    }
}
