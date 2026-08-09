package com.agentguard.audit.service;

import com.agentguard.audit.domain.AuditLedgerEntryEntity;
import com.agentguard.audit.repository.AuditLedgerEntryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

@Service
public class AuditLedgerService {

    private static final Logger log = LoggerFactory.getLogger(AuditLedgerService.class);
    private static final String GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000";
    private static final String AUDIT_KAFKA_TOPIC = "agentguard.audit.events";

    private final AuditLedgerEntryRepository auditLedgerEntryRepository;
    private final Optional<KafkaTemplate<String, Object>> kafkaTemplateOpt;
    private final ObjectMapper objectMapper;

    public AuditLedgerService(AuditLedgerEntryRepository auditLedgerEntryRepository,
                              Optional<KafkaTemplate<String, Object>> kafkaTemplateOpt,
                              ObjectMapper objectMapper) {
        this.auditLedgerEntryRepository = auditLedgerEntryRepository;
        this.kafkaTemplateOpt = kafkaTemplateOpt;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AuditLedgerEntryEntity recordAuditEntry(String agentId, String userId, String taskId,
                                                    String toolName, String actionType, String decision,
                                                    double riskScore, Map<String, Object> explanation) {
        Instant timestamp = Instant.now();

        String previousHash = auditLedgerEntryRepository.findTopByOrderByAuditIdDesc()
                .map(AuditLedgerEntryEntity::getEntryHash)
                .orElse(GENESIS_HASH);

        String explanationJson = null;
        if (explanation != null && !explanation.isEmpty()) {
            try {
                explanationJson = objectMapper.writeValueAsString(explanation);
            } catch (Exception e) {
                log.warn("Failed to serialize explanation to JSON: {}", e.getMessage());
            }
        }

        String dataToHash = String.format("%s|%s|%s|%s|%s|%s|%s|%.4f|%s",
                timestamp.toEpochMilli(), agentId, userId, taskId, toolName, actionType, decision, riskScore, previousHash);
        String entryHash = calculateSha256(dataToHash);

        AuditLedgerEntryEntity entry = AuditLedgerEntryEntity.builder()
                .entryHash(entryHash)
                .previousHash(previousHash)
                .agentId(agentId)
                .userId(userId)
                .taskId(taskId)
                .toolName(toolName)
                .actionType(actionType)
                .decision(decision)
                .riskScore(riskScore)
                .explanationJson(explanationJson)
                .timestamp(timestamp)
                .build();

        AuditLedgerEntryEntity saved = auditLedgerEntryRepository.save(entry);
        log.info("Recorded cryptographic audit entry #{}: hash={} decision={} agent={}",
                saved.getAuditId(), entryHash.substring(0, 12), decision, agentId);

        kafkaTemplateOpt.ifPresent(kafkaTemplate -> {
            try {
                kafkaTemplate.send(AUDIT_KAFKA_TOPIC, taskId, saved);
            } catch (Exception e) {
                log.error("Failed to stream audit event to Kafka topic {}: {}", AUDIT_KAFKA_TOPIC, e.getMessage());
            }
        });

        return saved;
    }

    private String calculateSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to calculate SHA-256 hash digest", e);
        }
    }
}
