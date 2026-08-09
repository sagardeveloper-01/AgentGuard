package com.agentguard.experiment.controller;

import com.agentguard.enforcement.experiment.EnforcementMode;
import com.agentguard.experiment.dto.ExperimentSummaryReport;
import com.agentguard.experiment.service.ExperimentDatasetExporter;
import com.agentguard.experiment.service.SecurityAttackSimulatorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/experiment")
public class ExperimentController {

    private static final Logger log = LoggerFactory.getLogger(ExperimentController.class);

    private final SecurityAttackSimulatorService simulatorService;
    private final ExperimentDatasetExporter datasetExporter;

    public ExperimentController(SecurityAttackSimulatorService simulatorService,
                                ExperimentDatasetExporter datasetExporter) {
        this.simulatorService = simulatorService;
        this.datasetExporter = datasetExporter;
    }

    @PostMapping("/run-scenarios")
    public ResponseEntity<ExperimentSummaryReport> runScenarios(
            @RequestParam(defaultValue = "DYNAMIC_TRAJECTORY_AWARE") String mode) {
        EnforcementMode enforcementMode = parseMode(mode);
        log.info("Triggering Security Attack Simulation run for mode {}", enforcementMode);
        ExperimentSummaryReport report = simulatorService.runEvaluationWorkload(enforcementMode);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/results")
    public ResponseEntity<ExperimentSummaryReport> getResults(
            @RequestParam(defaultValue = "DYNAMIC_TRAJECTORY_AWARE") String mode) {
        EnforcementMode enforcementMode = parseMode(mode);
        ExperimentSummaryReport report = simulatorService.runEvaluationWorkload(enforcementMode);
        return ResponseEntity.ok(report);
    }

    @GetMapping(value = "/export/json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> exportJson(
            @RequestParam(defaultValue = "DYNAMIC_TRAJECTORY_AWARE") String mode) {
        EnforcementMode enforcementMode = parseMode(mode);
        ExperimentSummaryReport report = simulatorService.runEvaluationWorkload(enforcementMode);
        String json = datasetExporter.exportToJson(report);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=agentguard_experiment_" + mode + ".json")
                .body(json);
    }

    @GetMapping(value = "/export/csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv(
            @RequestParam(defaultValue = "DYNAMIC_TRAJECTORY_AWARE") String mode) {
        EnforcementMode enforcementMode = parseMode(mode);
        ExperimentSummaryReport report = simulatorService.runEvaluationWorkload(enforcementMode);
        String csv = datasetExporter.exportToCsv(report);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=agentguard_experiment_" + mode + ".csv")
                .body(csv);
    }

    private EnforcementMode parseMode(String mode) {
        try {
            return EnforcementMode.valueOf(mode.toUpperCase());
        } catch (Exception e) {
            return EnforcementMode.DYNAMIC_TRAJECTORY_AWARE;
        }
    }
}
