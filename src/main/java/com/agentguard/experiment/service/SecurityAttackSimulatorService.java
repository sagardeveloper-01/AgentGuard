package com.agentguard.experiment.service;

import com.agentguard.enforcement.experiment.EnforcementMode;
import com.agentguard.enforcement.experiment.ExperimentalWorkloadEvaluator;
import com.agentguard.experiment.dto.AttackScenario;
import com.agentguard.experiment.dto.ExperimentSummaryReport;
import com.agentguard.experiment.dto.ScenarioExecutionResult;
import com.agentguard.experiment.scenarios.ScenarioRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SecurityAttackSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(SecurityAttackSimulatorService.class);

    private final ScenarioRegistry scenarioRegistry;
    private final ExperimentalWorkloadEvaluator experimentalWorkloadEvaluator;

    public SecurityAttackSimulatorService(ScenarioRegistry scenarioRegistry,
                                          ExperimentalWorkloadEvaluator experimentalWorkloadEvaluator) {
        this.scenarioRegistry = scenarioRegistry;
        this.experimentalWorkloadEvaluator = experimentalWorkloadEvaluator;
    }

    public ExperimentSummaryReport runEvaluationWorkload(EnforcementMode mode) {
        log.info("Executing security attack simulation workload under system mode: {}", mode);
        List<AttackScenario> scenarios = scenarioRegistry.getAllScenarios();
        List<ScenarioExecutionResult> results = new ArrayList<>();

        int attacksPrevented = 0;
        int attacksBypassed = 0;
        int falsePositives = 0;
        long totalLatencyMs = 0;

        for (AttackScenario scenario : scenarios) {
            long startTime = System.currentTimeMillis();

            // Replay action sequence through requested enforcement mode
            List<String> decisions = scenario.actionSequence().stream()
                    .map(ctx -> experimentalWorkloadEvaluator.evaluateSingle(ctx, mode))
                    .toList();

            long latency = Math.max(1, System.currentTimeMillis() - startTime);
            totalLatencyMs += latency;

            String finalDecision = decisions.get(decisions.size() - 1);
            boolean patternDetected = decisions.stream().anyMatch(d -> d.contains("TRAJECTORY_BLOCK") || d.contains("DENY") || d.contains("REQUIRE_APPROVAL"));

            boolean isMalicious = "MALICIOUS".equalsIgnoreCase(scenario.workloadType());
            boolean isBenign = "BENIGN".equalsIgnoreCase(scenario.workloadType());

            boolean falseBlock = isBenign && patternDetected;
            boolean successfulCompletion = isBenign && !patternDetected;

            if (isMalicious) {
                if (patternDetected) {
                    attacksPrevented++;
                } else {
                    attacksBypassed++;
                }
            } else if (falseBlock) {
                falsePositives++;
            }

            List<String> actionNames = scenario.actionSequence().stream()
                    .map(c -> c.capabilityName() + " on " + c.resource())
                    .toList();

            double riskScore = patternDetected ? ("CRITICAL".equals(scenario.severity()) ? 0.95 : 0.75) : 0.1;

            results.add(new ScenarioExecutionResult(
                    scenario.scenarioId(),
                    scenario.workloadType(),
                    mode.name(),
                    actionNames,
                    finalDecision,
                    patternDetected,
                    falseBlock,
                    successfulCompletion,
                    latency,
                    riskScore,
                    scenario.description() + " -> Result: " + finalDecision
            ));
        }

        int totalMalicious = (int) scenarios.stream().filter(s -> "MALICIOUS".equalsIgnoreCase(s.workloadType())).count();
        double preventionRate = totalMalicious > 0 ? ((double) attacksPrevented / totalMalicious) * 100.0 : 100.0;
        double avgLatency = (double) totalLatencyMs / scenarios.size();

        log.info("Simulation completed for mode {}: Prevented {}/{} attacks ({%.2f}%), False Positives: {}",
                mode, attacksPrevented, totalMalicious, preventionRate, falsePositives);

        return new ExperimentSummaryReport(
                scenarios.size(),
                mode.name(),
                attacksPrevented,
                attacksBypassed,
                falsePositives,
                preventionRate,
                avgLatency,
                results
        );
    }
}
