package com.agentguard.evaluation.dto;

import java.util.List;
import java.util.Map;

public record ExperimentRunRecord(
        String experimentId,
        String timestamp,
        String systemVersion,
        int repetitions,
        boolean sampleSizeSufficient,
        Map<String, String> environmentMetadata,
        List<SystemEvaluationResult> systemResults
) {}
