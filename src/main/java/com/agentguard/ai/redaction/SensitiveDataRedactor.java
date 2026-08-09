package com.agentguard.ai.redaction;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class SensitiveDataRedactor {

    private static final Pattern BEARER_TOKEN_PATTERN = Pattern.compile("Bearer\\s+[A-Za-z0-9\\-\\._~\\+\\/]+=*", Pattern.CASE_INSENSITIVE);
    private static final Pattern API_KEY_PATTERN = Pattern.compile("(api[_-]?key|secret|password|auth[_-]?token)\\s*[:=]\\s*[\"']?[A-Za-z0-9\\-_\\+\\/=]+[\"']?", Pattern.CASE_INSENSITIVE);
    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile("\\b(?:\\d[ -]*?){13,16}\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern SSN_PATTERN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");

    public String redact(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }

        String redacted = text;
        redacted = BEARER_TOKEN_PATTERN.matcher(redacted).replaceAll("Bearer [REDACTED_TOKEN]");
        redacted = API_KEY_PATTERN.matcher(redacted).replaceAll("$1=[REDACTED_CREDENTIAL]");
        redacted = CREDIT_CARD_PATTERN.matcher(redacted).replaceAll("[REDACTED_CREDIT_CARD]");
        redacted = EMAIL_PATTERN.matcher(redacted).replaceAll("[REDACTED_EMAIL]");
        redacted = SSN_PATTERN.matcher(redacted).replaceAll("[REDACTED_SSN]");

        return redacted;
    }
}
