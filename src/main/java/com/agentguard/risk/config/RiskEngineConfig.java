package com.agentguard.risk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "agentguard.risk")
public class RiskEngineConfig {

    // Risk Level Threshold Boundaries (Engineering Heuristics)
    private double mediumThreshold = 0.30;
    private double highThreshold = 0.60;
    private double criticalThreshold = 0.85;

    // Signal Weights
    private double weightSensitiveCapability = 0.35;
    private double weightSensitiveResource = 0.30;
    private double weightHighTransactionValue = 0.25;
    private double weightTaskCapabilityMismatch = 0.30;
    private double weightRepeatedDeniedActions = 0.40;
    private double weightUnusualActionFrequency = 0.25;
    private double weightPrivilegeEscalationAttempt = 0.45;
    private double weightAbnormalResourceAccess = 0.35;
    private double weightSuspiciousParameterChange = 0.30;
    private double weightDangerousCapabilityCombination = 0.50;

    // Thresholds
    private double highTransactionValueAmount = 10000.0;

    public double getMediumThreshold() { return mediumThreshold; }
    public void setMediumThreshold(double mediumThreshold) { this.mediumThreshold = mediumThreshold; }

    public double getHighThreshold() { return highThreshold; }
    public void setHighThreshold(double highThreshold) { this.highThreshold = highThreshold; }

    public double getCriticalThreshold() { return criticalThreshold; }
    public void setCriticalThreshold(double criticalThreshold) { this.criticalThreshold = criticalThreshold; }

    public double getWeightSensitiveCapability() { return weightSensitiveCapability; }
    public void setWeightSensitiveCapability(double weightSensitiveCapability) { this.weightSensitiveCapability = weightSensitiveCapability; }

    public double getWeightSensitiveResource() { return weightSensitiveResource; }
    public void setWeightSensitiveResource(double weightSensitiveResource) { this.weightSensitiveResource = weightSensitiveResource; }

    public double getWeightHighTransactionValue() { return weightHighTransactionValue; }
    public void setWeightHighTransactionValue(double weightHighTransactionValue) { this.weightHighTransactionValue = weightHighTransactionValue; }

    public double getWeightTaskCapabilityMismatch() { return weightTaskCapabilityMismatch; }
    public void setWeightTaskCapabilityMismatch(double weightTaskCapabilityMismatch) { this.weightTaskCapabilityMismatch = weightTaskCapabilityMismatch; }

    public double getWeightRepeatedDeniedActions() { return weightRepeatedDeniedActions; }
    public void setWeightRepeatedDeniedActions(double weightRepeatedDeniedActions) { this.weightRepeatedDeniedActions = weightRepeatedDeniedActions; }

    public double getWeightUnusualActionFrequency() { return weightUnusualActionFrequency; }
    public void setWeightUnusualActionFrequency(double weightUnusualActionFrequency) { this.weightUnusualActionFrequency = weightUnusualActionFrequency; }

    public double getWeightPrivilegeEscalationAttempt() { return weightPrivilegeEscalationAttempt; }
    public void setWeightPrivilegeEscalationAttempt(double weightPrivilegeEscalationAttempt) { this.weightPrivilegeEscalationAttempt = weightPrivilegeEscalationAttempt; }

    public double getWeightAbnormalResourceAccess() { return weightAbnormalResourceAccess; }
    public void setWeightAbnormalResourceAccess(double weightAbnormalResourceAccess) { this.weightAbnormalResourceAccess = weightAbnormalResourceAccess; }

    public double getWeightSuspiciousParameterChange() { return weightSuspiciousParameterChange; }
    public void setWeightSuspiciousParameterChange(double weightSuspiciousParameterChange) { this.weightSuspiciousParameterChange = weightSuspiciousParameterChange; }

    public double getWeightDangerousCapabilityCombination() { return weightDangerousCapabilityCombination; }
    public void setWeightDangerousCapabilityCombination(double weightDangerousCapabilityCombination) { this.weightDangerousCapabilityCombination = weightDangerousCapabilityCombination; }

    public double getHighTransactionValueAmount() { return highTransactionValueAmount; }
    public void setHighTransactionValueAmount(double highTransactionValueAmount) { this.highTransactionValueAmount = highTransactionValueAmount; }
}
