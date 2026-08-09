package com.agentguard.experiment.service;

import com.agentguard.experiment.dto.ExperimentSummaryReport;
import com.agentguard.experiment.dto.ScenarioExecutionResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.StringWriter;

@Service
public class ExperimentDatasetExporter {

    private final ObjectMapper objectMapper;

    public ExperimentDatasetExporter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String exportToJson(ExperimentSummaryReport report) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(report);
        } catch (Exception e) {
            return "{\"error\":\"Failed to export experiment dataset to JSON: " + e.getMessage() + "\"}";
        }
    }

    public String exportToCsv(ExperimentSummaryReport report) {
        StringBuilder csv = new StringBuilder();
        csv.append("ScenarioID,WorkloadType,SystemConfiguration,FinalDecision,PatternDetected,FalseBlock,SuccessfulCompletion,LatencyMs,RiskScore,Explanation\n");

        for (ScenarioExecutionResult res : report.results()) {
            csv.append(escapeCsv(res.scenarioId())).append(",")
               .append(escapeCsv(res.workloadType())).append(",")
               .append(escapeCsv(res.systemConfiguration())).append(",")
               .append(escapeCsv(res.finalDecision())).append(",")
               .append(res.patternDetected()).append(",")
               .append(res.falseBlock()).append(",")
               .append(res.successfulCompletion()).append(",")
               .append(res.latencyMs()).append(",")
               .append(res.riskScore()).append(",")
               .append(escapeCsv(res.explanation())).append("\n");
        }

        return csv.toString();
    }

    private String escapeCsv(String input) {
        if (input == null) return "\"\"";
        return "\"" + input.replace("\"", "\"\"") + "\"";
    }
}
