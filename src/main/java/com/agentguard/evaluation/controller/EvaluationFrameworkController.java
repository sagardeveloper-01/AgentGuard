package com.agentguard.evaluation.controller;

import com.agentguard.evaluation.dto.ExperimentRunRecord;
import com.agentguard.evaluation.service.ExperimentRunnerService;
import com.agentguard.evaluation.service.ResearchPaperReportGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/evaluation")
public class EvaluationFrameworkController {

    private static final Logger log = LoggerFactory.getLogger(EvaluationFrameworkController.class);

    private final ExperimentRunnerService experimentRunnerService;
    private final ResearchPaperReportGenerator reportGenerator;
    private final ObjectMapper objectMapper;

    public EvaluationFrameworkController(ExperimentRunnerService experimentRunnerService,
                                         ResearchPaperReportGenerator reportGenerator,
                                         ObjectMapper objectMapper) {
        this.experimentRunnerService = experimentRunnerService;
        this.reportGenerator = reportGenerator;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/run-experiment")
    public ResponseEntity<ExperimentRunRecord> runExperiment(
            @RequestParam(defaultValue = "5") int repetitions) {
        log.info("Triggering formal evaluation framework experiment run with N={} repetitions", repetitions);
        ExperimentRunRecord record = experimentRunnerService.runFullExperiment(repetitions);
        return ResponseEntity.ok(record);
    }

    @GetMapping(value = "/report/markdown", produces = MediaType.TEXT_MARKDOWN_VALUE)
    public ResponseEntity<String> getMarkdownReport(
            @RequestParam(defaultValue = "5") int repetitions) {
        ExperimentRunRecord record = experimentRunnerService.runFullExperiment(repetitions);
        String markdown = reportGenerator.generateMarkdownReport(record);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=agentguard_research_report.md")
                .body(markdown);
    }

    @GetMapping(value = "/report/json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getJsonReport(
            @RequestParam(defaultValue = "5") int repetitions) {
        ExperimentRunRecord record = experimentRunnerService.runFullExperiment(repetitions);
        try {
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(record);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=agentguard_research_report.json")
                    .body(json);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("{\"error\":\"Failed to export JSON: " + e.getMessage() + "\"}");
        }
    }
}
