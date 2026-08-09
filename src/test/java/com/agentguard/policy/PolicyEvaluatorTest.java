package com.agentguard.policy;

import com.agentguard.policy.domain.PolicyEntity;
import com.agentguard.policy.domain.PolicyRuleEntity;
import com.agentguard.policy.repository.PolicyRepository;
import com.agentguard.policy.service.PolicyEvaluationContext;
import com.agentguard.policy.service.PolicyEvaluationResult;
import com.agentguard.policy.service.PolicyEvaluator;
import com.agentguard.policy.service.PolicyEvaluatorImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PolicyEvaluatorTest {

    @Mock
    private PolicyRepository policyRepository;

    @InjectMocks
    private PolicyEvaluatorImpl policyEvaluator;

    private PolicyEntity samplePolicy;

    @BeforeEach
    void setUp() {
        PolicyRuleEntity rule1 = PolicyRuleEntity.builder()
                .ruleId("rule-001")
                .toolName("PAYMENT_API")
                .actionType("TRANSFER")
                .conditionSpel("#params['amount'] > 5000")
                .effect("REQUIRE_HUMAN_APPROVAL")
                .build();

        PolicyRuleEntity rule2 = PolicyRuleEntity.builder()
                .ruleId("rule-002")
                .toolName("DATABASE_TOOL")
                .actionType("EXECUTE_QUERY")
                .conditionSpel("#params['query'].toLowerCase().contains('drop table')")
                .effect("DENY")
                .build();

        samplePolicy = PolicyEntity.builder()
                .policyId("pol-001")
                .name("Financial and Safety Restrictions")
                .priority(1)
                .enabled(true)
                .rules(List.of(rule1, rule2))
                .build();
    }

    @Test
    void testSpelConditionMatchRequireApproval() {
        when(policyRepository.findByEnabledTrueOrderByPriorityAsc()).thenReturn(List.of(samplePolicy));

        PolicyEvaluationContext context = new PolicyEvaluationContext(
                "agent-1", "user-1", "task-1", "PAYMENT_API", "TRANSFER", Map.of("amount", 7500));

        PolicyEvaluationResult result = policyEvaluator.evaluate(context);

        assertEquals("REQUIRE_HUMAN_APPROVAL", result.decision());
        assertEquals("rule-001", result.matchedRuleId());
        assertEquals("pol-001", result.matchedPolicyId());
    }

    @Test
    void testSpelConditionMatchDeny() {
        when(policyRepository.findByEnabledTrueOrderByPriorityAsc()).thenReturn(List.of(samplePolicy));

        PolicyEvaluationContext context = new PolicyEvaluationContext(
                "agent-1", "user-1", "task-1", "DATABASE_TOOL", "EXECUTE_QUERY",
                Map.of("query", "DROP TABLE users;"));

        PolicyEvaluationResult result = policyEvaluator.evaluate(context);

        assertEquals("DENY", result.decision());
        assertEquals("rule-002", result.matchedRuleId());
    }

    @Test
    void testDefaultAllowWhenNoRuleMatches() {
        when(policyRepository.findByEnabledTrueOrderByPriorityAsc()).thenReturn(List.of(samplePolicy));

        PolicyEvaluationContext context = new PolicyEvaluationContext(
                "agent-1", "user-1", "task-1", "PAYMENT_API", "TRANSFER", Map.of("amount", 100));

        PolicyEvaluationResult result = policyEvaluator.evaluate(context);

        assertEquals("ALLOW", result.decision());
        assertNull(result.matchedRuleId());
    }
}
