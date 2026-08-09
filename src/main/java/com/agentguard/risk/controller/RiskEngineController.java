package com.agentguard.risk.controller;

import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.risk.dto.RiskAssessment;
import com.agentguard.risk.service.ExplainableRiskEngine;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/risk")
public class RiskEngineController {

    private static final Logger log = LoggerFactory.getLogger(RiskEngineController.class);

    private final ExplainableRiskEngine explainableRiskEngine;

    public RiskEngineController(ExplainableRiskEngine explainableRiskEngine) {
        this.explainableRiskEngine = explainableRiskEngine;
    }

    @PostMapping("/evaluate")
    public ResponseEntity<RiskAssessment> evaluateRisk(@Valid @RequestBody AuthorizationContext context) {
        log.info("Received request for explainable risk evaluation (agent: {}, capability: {})",
                context.agentId(), context.capabilityName());

        RiskAssessment assessment = explainableRiskEngine.evaluateRisk(context);
        return ResponseEntity.ok(assessment);
    }
}
