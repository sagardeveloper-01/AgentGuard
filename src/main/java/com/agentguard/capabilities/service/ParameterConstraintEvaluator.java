package com.agentguard.capabilities.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ParameterConstraintEvaluator {

    private static final Logger log = LoggerFactory.getLogger(ParameterConstraintEvaluator.class);
    private final ObjectMapper objectMapper;

    public ParameterConstraintEvaluator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ParameterConstraintResult evaluate(String constraintsJson, Map<String, Object> requestParameters) {
        if (constraintsJson == null || constraintsJson.isBlank()) {
            return ParameterConstraintResult.pass(); // No constraints declared
        }

        if (requestParameters == null) {
            return ParameterConstraintResult.fail("Request parameters payload is missing or null.");
        }

        try {
            Map<String, Object> constraints = objectMapper.readValue(constraintsJson, new TypeReference<Map<String, Object>>() {});

            // 1. Check maxAmount / maxTransactionValue limit
            if (constraints.containsKey("maxAmount")) {
                double maxAmount = ((Number) constraints.get("maxAmount")).doubleValue();
                Object reqAmountObj = requestParameters.get("amount");
                if (reqAmountObj == null) {
                    return ParameterConstraintResult.fail("Parameter 'amount' is required by capability grant constraint.");
                }
                double reqAmount = ((Number) reqAmountObj).doubleValue();
                if (reqAmount > maxAmount) {
                    log.warn("Parameter constraint violation: Request amount ({}) exceeds max allowed limit ({})", reqAmount, maxAmount);
                    return ParameterConstraintResult.fail("Transaction amount " + reqAmount + " exceeds maximum allowed capability limit of " + maxAmount + ".");
                }
            }

            // 2. Check currency matching
            if (constraints.containsKey("currency")) {
                String allowedCurrency = String.valueOf(constraints.get("currency"));
                Object reqCurrencyObj = requestParameters.get("currency");
                if (reqCurrencyObj == null || !allowedCurrency.equalsIgnoreCase(String.valueOf(reqCurrencyObj))) {
                    return ParameterConstraintResult.fail("Currency mismatch. Allowed: " + allowedCurrency + ", Requested: " + reqCurrencyObj);
                }
            }

            // 3. Check allowedStates / allowedOrderStates
            if (constraints.containsKey("allowedOrderStates")) {
                List<?> allowedStates = (List<?>) constraints.get("allowedOrderStates");
                Object reqStateObj = requestParameters.get("orderState");
                if (reqStateObj == null || !allowedStates.contains(String.valueOf(reqStateObj))) {
                    return ParameterConstraintResult.fail("Order state '" + reqStateObj + "' is not permitted. Allowed states: " + allowedStates);
                }
            }

            // 4. Check specific resource match (e.g. orderId / customerId match)
            if (constraints.containsKey("resourceId")) {
                String allowedResource = String.valueOf(constraints.get("resourceId"));
                Object reqResourceObj = requestParameters.get("resourceId");
                if (reqResourceObj == null || !allowedResource.equals(String.valueOf(reqResourceObj))) {
                    return ParameterConstraintResult.fail("Resource ID mismatch. Authorized resource: " + allowedResource + ", Requested: " + reqResourceObj);
                }
            }

            return ParameterConstraintResult.pass();
        } catch (Exception e) {
            log.error("Failed to parse or evaluate parameter constraints JSON: {}", constraintsJson, e);
            return ParameterConstraintResult.fail("Malformed or unparseable capability parameter constraints payload.");
        }
    }
}
