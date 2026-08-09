package com.agentguard.observability;

import com.agentguard.ai.provider.MockLlmProviderAdapter;
import com.agentguard.health.AgentGuardHealthIndicator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.*;

class ObservabilityAndOperationsTest {

    private SimpleMeterRegistry registry;
    private AgentGuardMetrics metrics;
    private MockLlmProviderAdapter mockLlmProviderAdapter;
    private AgentGuardHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new AgentGuardMetrics(registry);
        mockLlmProviderAdapter = new MockLlmProviderAdapter();
        healthIndicator = new AgentGuardHealthIndicator(mockLlmProviderAdapter);
    }

    @Test
    void test1_PrometheusMetricsIncrementAccurately() {
        metrics.recordHttpRequest();
        metrics.recordAuthDecision("ALLOW");
        metrics.recordAuthDecision("DENY");
        metrics.recordApproval();
        metrics.recordRiskAssessment();
        metrics.recordTrajectoryDetection();
        metrics.recordToolExecution(150);
        metrics.recordKafkaLag();
        metrics.recordDbOperation();
        metrics.recordRedisOperation();
        metrics.recordLlmCall();
        metrics.recordLlmFailure();

        assertEquals(1.0, registry.get("agentguard.http.requests.total").counter().count());
        assertEquals(2.0, registry.get("agentguard.authorization.decisions.total").counter().count());
        assertEquals(1.0, registry.get("agentguard.authorization.denials.total").counter().count());
        assertEquals(1.0, registry.get("agentguard.approvals.total").counter().count());
        assertEquals(1.0, registry.get("agentguard.risk.assessments.total").counter().count());
        assertEquals(1.0, registry.get("agentguard.trajectory.detections.total").counter().count());
        assertEquals(1.0, registry.get("agentguard.llm.failures.total").counter().count());
    }

    @Test
    void test2_HealthIndicatorReportsStatusAcrossDependencies() {
        Health health = healthIndicator.health();
        assertEquals(Status.UP, health.getStatus());

        assertTrue(health.getDetails().containsKey("postgresql"));
        assertTrue(health.getDetails().containsKey("redis"));
        assertTrue(health.getDetails().containsKey("kafka"));
        assertTrue(health.getDetails().containsKey("llmProvider"));
        assertTrue(health.getDetails().containsKey("downstreamTools"));
    }

    @Test
    void test3_PostgresOutageTriggersFailClosedStatus() {
        healthIndicator.setPostgresUp(false); // Simulate PostgreSQL failure
        Health health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus(), "PostgreSQL outage must trigger DOWN status for fail-closed security");
        assertTrue(health.getDetails().get("postgresql").toString().contains("Fail-Closed"));
    }

    @Test
    void test4_LlmOutageTriggersDegradedDeterministicFallback() {
        mockLlmProviderAdapter.setAvailable(false); // Simulate LLM outage
        Health health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus(), "System must remain UP during LLM outage (deterministic fallback)");
        assertTrue(health.getDetails().get("llmProvider").toString().contains("Deterministic Policy Fallback"));
    }
}
