package com.agentguard.trajectory.controller;

import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import com.agentguard.trajectory.service.TrajectoryEngineService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/trajectory")
public class TrajectoryController {

    private static final Logger log = LoggerFactory.getLogger(TrajectoryController.class);

    private final TrajectoryEngineService trajectoryEngineService;

    public TrajectoryController(TrajectoryEngineService trajectoryEngineService) {
        this.trajectoryEngineService = trajectoryEngineService;
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TrajectoryAnalysisResult> getTaskTrajectory(@PathVariable String taskId) {
        log.info("Fetching trajectory analysis for task ID: {}", taskId);
        TrajectoryAnalysisResult result = trajectoryEngineService.evaluateTaskTrajectory(taskId);
        return ResponseEntity.ok(result);
    }
}
