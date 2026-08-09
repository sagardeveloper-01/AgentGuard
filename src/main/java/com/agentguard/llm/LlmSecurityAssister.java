package com.agentguard.llm;

import java.util.Map;

public interface LlmSecurityAssister {
    LlmAdvisoryResult analyze(String goalDescription, String toolName, String actionType, Map<String, Object> parameters);
}
