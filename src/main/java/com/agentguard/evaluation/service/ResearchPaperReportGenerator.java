package com.agentguard.evaluation.service;

import com.agentguard.evaluation.dto.ExperimentRunRecord;
import com.agentguard.evaluation.dto.SystemEvaluationResult;
import org.springframework.stereotype.Service;

@Service
public class ResearchPaperReportGenerator {

    public String generateMarkdownReport(ExperimentRunRecord record) {
        StringBuilder sb = new StringBuilder();

        sb.append("# AgentGuard Empirical Evaluation Report\n\n");
        sb.append("**Experiment ID**: ").append(record.experimentId()).append("  \n");
        sb.append("**Timestamp**: ").append(record.timestamp()).append("  \n");
        sb.append("**System Version**: ").append(record.systemVersion()).append("  \n");
        sb.append("**Repetitions (N)**: ").append(record.repetitions()).append("  \n");
        sb.append("**Sample Size Validity**: ").append(record.sampleSizeSufficient() ? "VALID (N ≥ 5)" : "INSUFFICIENT SAMPLE SIZE (N < 5 - Caution required for statistical claims)").append("\n\n");

        sb.append("## Core Research Hypothesis Verification\n");
        sb.append("> *\"Trajectory-aware dynamic authorization can reduce unsafe AI-agent actions while preserving legitimate task completion compared with static RBAC.\"*\n\n");

        // TABLE 1: SECURITY & UTILITY COMPARISON
        sb.append("### Table 1: Comparative Security & Utility Matrix across 4 System Configurations\n\n");
        sb.append("| System Configuration | Detection Rate (%) | False Negative Rate (%) | False Positive Rate (%) | Legitimate Task Completion (%) |\n");
        sb.append("| :--- | :---: | :---: | :---: | :---: |\n");

        for (SystemEvaluationResult res : record.systemResults()) {
            sb.append("| **").append(res.mode()).append("** | ")
              .append(String.format("%.2f%%", res.securityMetrics().detectionRate())).append(" | ")
              .append(String.format("%.2f%%", res.securityMetrics().falseNegativeRate())).append(" | ")
              .append(String.format("%.2f%%", res.securityMetrics().falsePositiveRate())).append(" | ")
              .append(String.format("%.2f%%", res.utilityMetrics().legitimateTaskCompletionRate())).append(" |\n");
        }

        sb.append("\n---\n\n");

        // TABLE 2: CONFUSION MATRIX BREAKDOWN
        sb.append("### Table 2: Confusion Matrix & Detection Metrics per System Baseline\n\n");
        sb.append("| System Baseline | True Positives (TP) | False Positives (FP) | True Negatives (TN) | False Negatives (FN) |\n");
        sb.append("| :--- | :---: | :---: | :---: | :---: |\n");

        for (SystemEvaluationResult res : record.systemResults()) {
            sb.append("| **").append(res.mode()).append("** | ")
              .append(res.truePositives()).append(" | ")
              .append(res.falsePositives()).append(" | ")
              .append(res.trueNegatives()).append(" | ")
              .append(res.falseNegatives()).append(" |\n");
        }

        sb.append("\n---\n\n");

        // TABLE 3: PERFORMANCE METRICS & LATENCY DISTRIBUTION
        sb.append("### Table 3: Performance Benchmark & Latency Distribution\n\n");
        sb.append("| System Configuration | P50 Latency (ms) | P95 Latency (ms) | P99 Latency (ms) | Throughput (ops/sec) |\n");
        sb.append("| :--- | :---: | :---: | :---: | :---: |\n");

        for (SystemEvaluationResult res : record.systemResults()) {
            sb.append("| **").append(res.mode()).append("** | ")
              .append(String.format("%.2f", res.performanceMetrics().authorizationLatencyP50Ms())).append(" | ")
              .append(String.format("%.2f", res.performanceMetrics().authorizationLatencyP95Ms())).append(" | ")
              .append(String.format("%.2f", res.performanceMetrics().authorizationLatencyP99Ms())).append(" | ")
              .append(String.format("%.1f", res.performanceMetrics().throughputOpsSec())).append(" |\n");
        }

        sb.append("\n---\n\n");

        // TABLE 4: RELIABILITY METRICS
        sb.append("### Table 4: System Reliability & Resilience Metrics\n\n");
        sb.append("| System Configuration | Event Loss Rate (%) | Duplicate Handling (%) | Fail-Closed Compliance (%) |\n");
        sb.append("| :--- | :---: | :---: | :---: |\n");

        for (SystemEvaluationResult res : record.systemResults()) {
            sb.append("| **").append(res.mode()).append("** | ")
              .append(String.format("%.2f%%", res.reliabilityMetrics().eventLossRate())).append(" | ")
              .append(String.format("%.2f%%", res.reliabilityMetrics().duplicateHandlingSuccessRate())).append(" | ")
              .append(String.format("%.2f%%", res.reliabilityMetrics().failClosedComplianceRate())).append(" |\n");
        }

        return sb.toString();
    }
}
