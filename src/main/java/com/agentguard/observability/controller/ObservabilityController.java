package com.agentguard.observability.controller;

import com.agentguard.observability.AgentGuardMetrics;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/observability")
public class ObservabilityController {

    private final AgentGuardMetrics metrics;

    public ObservabilityController(AgentGuardMetrics metrics) {
        this.metrics = metrics;
    }

    @GetMapping("/metrics-summary")
    public ResponseEntity<Map<String, String>> getMetricsSummary() {
        return ResponseEntity.ok(Map.of(
                "status", "ACTIVE",
                "prometheusEndpoint", "/actuator/prometheus",
                "healthEndpoint", "/actuator/health"
        ));
    }

    @GetMapping("/dashboards")
    public ResponseEntity<List<String>> listDashboards() {
        return ResponseEntity.ok(List.of(
                "1_agent_security_overview.json",
                "2_authorization_activity.json",
                "3_high_risk_agents.json",
                "4_security_incidents.json",
                "5_tool_performance.json",
                "6_approval_queue.json",
                "7_kafka_event_health.json",
                "8_ai_provider_health.json"
        ));
    }
}
