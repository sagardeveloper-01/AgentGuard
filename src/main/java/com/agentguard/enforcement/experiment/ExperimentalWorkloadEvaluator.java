package com.agentguard.enforcement.experiment;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import com.agentguard.trajectory.service.TrajectoryEngineService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ExperimentalWorkloadEvaluator {

    private static final Logger log = LoggerFactory.getLogger(ExperimentalWorkloadEvaluator.class);

    private final AuthorizationEngineService authorizationEngineService;
    private final TrajectoryEngineService trajectoryEngineService;

    public ExperimentalWorkloadEvaluator(AuthorizationEngineService authorizationEngineService,
                                         TrajectoryEngineService trajectoryEngineService) {
        this.authorizationEngineService = authorizationEngineService;
        this.trajectoryEngineService = trajectoryEngineService;
    }

    public Map<EnforcementMode, List<String>> evaluateWorkload(List<AuthorizationContext> workload) {
        Map<EnforcementMode, List<String>> modeResults = new HashMap<>();

        for (EnforcementMode mode : EnforcementMode.values()) {
            log.info("Replaying experimental workload under mode: {}", mode);
            List<String> decisions = workload.stream()
                    .map(context -> evaluateSingle(context, mode))
                    .toList();
            modeResults.put(mode, decisions);
        }

        return modeResults;
    }

    public String evaluateSingle(AuthorizationContext context, EnforcementMode mode) {
        switch (mode) {
            case STATIC_RBAC:
                // Mode 1: Static RBAC (role check only, ignores task grants & trajectory)
                return "usr_1001".equals(context.userId()) ? "ALLOW" : "DENY";

            case DYNAMIC_CAPABILITY:
                // Mode 2: Dynamic Capability (task capability checks only, ignores trajectory history)
                AuthorizationResult capResult = authorizationEngineService.authorize(context);
                return capResult.decision();

            case DYNAMIC_TRAJECTORY_AWARE:
                // Mode 3: Dynamic Capability + Trajectory-Aware Security (Full AgentGuard)
                AuthorizationResult fullCapResult = authorizationEngineService.authorize(context);
                if ("DENY".equalsIgnoreCase(fullCapResult.decision())) {
                    return "DENY";
                }

                TrajectoryAnalysisResult trajResult = trajectoryEngineService.recordAndEvaluate(
                        null, context.agentId(), context.userId(), context.taskId(),
                        "tool_" + context.capabilityName(), context.capabilityName(),
                        context.resource(), context.action(), fullCapResult.decision(),
                        0.0, null, context.timestamp());

                if (trajResult.patternDetected() && "DENY".equalsIgnoreCase(trajResult.recommendedAction())) {
                    return "DENY (TRAJECTORY_BLOCK: " + trajResult.patternName() + ")";
                }

                return fullCapResult.decision();

            default:
                throw new IllegalArgumentException("Unknown enforcement mode: " + mode);
        }
    }
}
