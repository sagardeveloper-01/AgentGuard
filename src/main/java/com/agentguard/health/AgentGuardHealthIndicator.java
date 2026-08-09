package com.agentguard.health;

import com.agentguard.ai.provider.LlmProviderAdapter;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component("agentGuardHealth")
public class AgentGuardHealthIndicator implements HealthIndicator {

    private final LlmProviderAdapter llmProviderAdapter;
    private boolean postgresUp = true;
    private boolean redisUp = true;
    private boolean kafkaUp = true;

    public AgentGuardHealthIndicator(LlmProviderAdapter llmProviderAdapter) {
        this.llmProviderAdapter = llmProviderAdapter;
    }

    @Override
    public Health health() {
        Map<String, Object> details = new HashMap<>();

        boolean llmUp = llmProviderAdapter != null && llmProviderAdapter.isAvailable();

        details.put("postgresql", postgresUp ? "UP" : "DOWN (Fail-Closed Enforcement Active)");
        details.put("redis", redisUp ? "UP" : "DEGRADED (In-Memory Fallback Active)");
        details.put("kafka", kafkaUp ? "UP" : "DEGRADED (Local Audit Ledger Fallback Active)");
        details.put("llmProvider", llmUp ? "UP" : "DEGRADED (Deterministic Policy Fallback Active)");
        details.put("downstreamTools", "UP");

        boolean overallHealthy = postgresUp;

        if (overallHealthy) {
            return Health.up().withDetails(details).build();
        } else {
            return Health.down().withDetails(details).build();
        }
    }

    public void setPostgresUp(boolean postgresUp) { this.postgresUp = postgresUp; }
    public void setRedisUp(boolean redisUp) { this.redisUp = redisUp; }
    public void setKafkaUp(boolean kafkaUp) { this.kafkaUp = kafkaUp; }
}
