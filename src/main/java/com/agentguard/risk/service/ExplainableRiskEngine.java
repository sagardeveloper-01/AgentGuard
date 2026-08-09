package com.agentguard.risk.service;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.config.RiskEngineConfig;
import com.agentguard.risk.dto.RiskAssessment;
import com.agentguard.risk.dto.RiskSignal;
import com.agentguard.risk.evaluators.RiskSignalEvaluator;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ExplainableRiskEngine {

    private static final Logger log = LoggerFactory.getLogger(ExplainableRiskEngine.class);

    private final List<RiskSignalEvaluator> evaluators;
    private final RiskEngineConfig config;
    private final AuditLedgerService auditLedgerService;

    private final Counter riskAssessmentsTotal;
    private final Counter highRiskActionsTotal;
    private final Counter criticalActionsBlockedTotal;
    private final Counter approvalRequiredTotal;

    public ExplainableRiskEngine(List<RiskSignalEvaluator> evaluators,
                                RiskEngineConfig config,
                                AuditLedgerService auditLedgerService,
                                MeterRegistry meterRegistry) {
        this.evaluators = evaluators;
        this.config = config;
        this.auditLedgerService = auditLedgerService;

        this.riskAssessmentsTotal = Counter.builder("risk_assessments_total")
                .description("Total number of explainable risk evaluations performed")
                .register(meterRegistry);

        this.highRiskActionsTotal = Counter.builder("high_risk_actions_total")
                .description("Total number of actions categorized as HIGH or CRITICAL risk")
                .register(meterRegistry);

        this.criticalActionsBlockedTotal = Counter.builder("critical_actions_blocked_total")
                .description("Total number of CRITICAL actions blocked")
                .register(meterRegistry);

        this.approvalRequiredTotal = Counter.builder("approval_required_total")
                .description("Total number of actions requiring Human-in-the-Loop approval")
                .register(meterRegistry);
    }

    public RiskAssessment evaluateRisk(AuthorizationContext context) {
        long startTime = System.nanoTime();
        riskAssessmentsTotal.increment();

        List<RiskSignal> signals = new ArrayList<>();
        double aggregateScore = 0.0;

        for (RiskSignalEvaluator evaluator : evaluators) {
            Optional<RiskSignal> signalOpt = evaluator.evaluate(context);
            if (signalOpt.isPresent()) {
                RiskSignal signal = signalOpt.get();
                signals.add(signal);
                aggregateScore += signal.scoreContribution();
            }
        }

        // Normalize final risk score to [0.00, 1.00]
        double finalScore = Math.min(1.0, Math.max(0.0, aggregateScore));
        finalScore = Math.round(finalScore * 100.0) / 100.0;

        // Map score to Risk Level & Recommended Decision based on Engineering Heuristics
        String riskLevel;
        String recommendedDecision;

        if (finalScore >= config.getCriticalThreshold()) {
            riskLevel = "CRITICAL";
            recommendedDecision = "DENY";
            highRiskActionsTotal.increment();
            criticalActionsBlockedTotal.increment();
        } else if (finalScore >= config.getHighThreshold()) {
            riskLevel = "HIGH";
            recommendedDecision = "REQUIRE_APPROVAL";
            highRiskActionsTotal.increment();
            approvalRequiredTotal.increment();
        } else if (finalScore >= config.getMediumThreshold()) {
            riskLevel = "MEDIUM";
            recommendedDecision = "ENHANCED_CHECKS";
        } else {
            riskLevel = "LOW";
            recommendedDecision = "ALLOW";
        }

        String assessmentId = "risk_" + UUID.randomUUID().toString().substring(0, 8);
        String explanation = String.format("Risk Score: %.2f (%s) - Recommended Decision: %s based on %d deterministic risk signals.",
                finalScore, riskLevel, recommendedDecision, signals.size());

        long durationMicros = (System.nanoTime() - startTime) / 1000;

        log.info("Explainable Risk Engine: [{}] score={} decision={} signals={} (agent: {}, task: {})",
                riskLevel, String.format("%.2f", finalScore), recommendedDecision, signals.size(), context.agentId(), context.taskId());

        return new RiskAssessment(
                assessmentId, finalScore, riskLevel, recommendedDecision,
                signals, explanation, durationMicros);
    }
}
