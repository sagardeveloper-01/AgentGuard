package com.agentguard.policy.service;

import com.agentguard.policy.domain.PolicyEntity;
import com.agentguard.policy.domain.PolicyRuleEntity;
import com.agentguard.policy.repository.PolicyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class PolicyEvaluatorImpl implements PolicyEvaluator {

    private static final Logger log = LoggerFactory.getLogger(PolicyEvaluatorImpl.class);

    private final PolicyRepository policyRepository;
    private final ExpressionParser expressionParser = new SpelExpressionParser();

    public PolicyEvaluatorImpl(PolicyRepository policyRepository) {
        this.policyRepository = policyRepository;
    }

    @Override
    public PolicyEvaluationResult evaluate(PolicyEvaluationContext context) {
        long startTime = System.nanoTime();
        List<String> evaluatedRuleIds = new ArrayList<>();

        List<PolicyEntity> activePolicies = policyRepository.findByEnabledTrueOrderByPriorityAsc();

        for (PolicyEntity policy : activePolicies) {
            for (PolicyRuleEntity rule : policy.getRules()) {
                if (!matchesToolAndAction(rule, context.toolName(), context.actionType())) {
                    continue;
                }

                evaluatedRuleIds.add(rule.getRuleId());

                boolean conditionMatched = evaluateSpelCondition(rule.getConditionSpel(), context);

                if (conditionMatched) {
                    long durationMicros = (System.nanoTime() - startTime) / 1000;
                    String explanation = String.format("Rule '%s' in Policy '%s' matched condition. Effect: %s",
                            rule.getRuleId(), policy.getName(), rule.getEffect());
                    log.info("Policy hit: {} -> {} for agent: {}", rule.getRuleId(), rule.getEffect(), context.agentId());
                    return PolicyEvaluationResult.hit(rule.getEffect(), rule.getRuleId(), policy.getPolicyId(),
                            explanation, evaluatedRuleIds, durationMicros);
                }
            }
        }

        long durationMicros = (System.nanoTime() - startTime) / 1000;
        return PolicyEvaluationResult.allowDefault(evaluatedRuleIds, durationMicros);
    }

    private boolean matchesToolAndAction(PolicyRuleEntity rule, String toolName, String actionType) {
        boolean toolMatch = rule.getToolName().equals("*") || rule.getToolName().equalsIgnoreCase(toolName);
        boolean actionMatch = rule.getActionType().equals("*") || rule.getActionType().equalsIgnoreCase(actionType);
        return toolMatch && actionMatch;
    }

    private boolean evaluateSpelCondition(String conditionSpel, PolicyEvaluationContext context) {
        if (conditionSpel == null || conditionSpel.isBlank()) {
            return true;
        }

        try {
            StandardEvaluationContext evalContext = new StandardEvaluationContext();
            evalContext.setVariable("params", context.parameters());
            evalContext.setVariable("agentId", context.agentId());
            evalContext.setVariable("userId", context.userId());
            evalContext.setVariable("taskId", context.taskId());
            evalContext.setVariable("toolName", context.toolName());
            evalContext.setVariable("actionType", context.actionType());

            Boolean result = expressionParser.parseExpression(conditionSpel).getValue(evalContext, Boolean.class);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.error("Failed to evaluate SpEL condition: '{}' for context: {}", conditionSpel, context, e);
            return false;
        }
    }
}
