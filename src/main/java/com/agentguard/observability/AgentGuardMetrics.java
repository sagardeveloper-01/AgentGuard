package com.agentguard.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class AgentGuardMetrics {

    private final Counter httpRequestsCounter;
    private final Counter authDecisionsCounter;
    private final Counter authDenialsCounter;
    private final Counter approvalsCounter;
    private final Counter riskAssessmentsCounter;
    private final Counter trajectoryDetectionsCounter;
    private final Timer toolExecutionTimer;
    private final Counter kafkaConsumerLagCounter;
    private final Counter dbOperationsCounter;
    private final Counter redisOperationsCounter;
    private final Counter llmCallsCounter;
    private final Counter llmFailuresCounter;

    public AgentGuardMetrics(MeterRegistry registry) {
        this.httpRequestsCounter = Counter.builder("agentguard.http.requests.total")
                .description("Total HTTP requests received")
                .register(registry);

        this.authDecisionsCounter = Counter.builder("agentguard.authorization.decisions.total")
                .description("Total authorization decisions made")
                .register(registry);

        this.authDenialsCounter = Counter.builder("agentguard.authorization.denials.total")
                .description("Total authorization denials")
                .register(registry);

        this.approvalsCounter = Counter.builder("agentguard.approvals.total")
                .description("Total human-in-the-loop approvals processed")
                .register(registry);

        this.riskAssessmentsCounter = Counter.builder("agentguard.risk.assessments.total")
                .description("Total explainable risk engine assessments")
                .register(registry);

        this.trajectoryDetectionsCounter = Counter.builder("agentguard.trajectory.detections.total")
                .description("Total sequence pattern detections")
                .register(registry);

        this.toolExecutionTimer = Timer.builder("agentguard.tool.execution.latency.seconds")
                .description("Downstream tool gateway execution latency")
                .register(registry);

        this.kafkaConsumerLagCounter = Counter.builder("agentguard.kafka.consumer.lag")
                .description("Kafka consumer lag events")
                .register(registry);

        this.dbOperationsCounter = Counter.builder("agentguard.db.operations.total")
                .description("Total PostgreSQL database operations")
                .register(registry);

        this.redisOperationsCounter = Counter.builder("agentguard.redis.operations.total")
                .description("Total Redis cache/idempotency operations")
                .register(registry);

        this.llmCallsCounter = Counter.builder("agentguard.llm.calls.total")
                .description("Total LLM security assister calls")
                .register(registry);

        this.llmFailuresCounter = Counter.builder("agentguard.llm.failures.total")
                .description("Total LLM provider failures / outages")
                .register(registry);
    }

    public void recordHttpRequest() { httpRequestsCounter.increment(); }
    public void recordAuthDecision(String decision) {
        authDecisionsCounter.increment();
        if ("DENY".equalsIgnoreCase(decision)) {
            authDenialsCounter.increment();
        }
    }
    public void recordApproval() { approvalsCounter.increment(); }
    public void recordRiskAssessment() { riskAssessmentsCounter.increment(); }
    public void recordTrajectoryDetection() { trajectoryDetectionsCounter.increment(); }
    public void recordToolExecution(long durationMs) { toolExecutionTimer.record(durationMs, TimeUnit.MILLISECONDS); }
    public void recordKafkaLag() { kafkaConsumerLagCounter.increment(); }
    public void recordDbOperation() { dbOperationsCounter.increment(); }
    public void recordRedisOperation() { redisOperationsCounter.increment(); }
    public void recordLlmCall() { llmCallsCounter.increment(); }
    public void recordLlmFailure() { llmFailuresCounter.increment(); }
}
