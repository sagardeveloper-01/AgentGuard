package com.agentguard.toolgateway.service;

import com.agentguard.toolgateway.domain.GatewayIdempotencyRecordEntity;
import com.agentguard.toolgateway.dto.ToolExecutionResponse;
import com.agentguard.toolgateway.repository.GatewayIdempotencyRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class IdempotencyEngineService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyEngineService.class);

    private final GatewayIdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyEngineService(GatewayIdempotencyRecordRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Optional<ToolExecutionResponse> findCachedResponse(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }

        Optional<GatewayIdempotencyRecordEntity> recordOpt = repository.findByIdempotencyKeyAndExpiresAtAfter(idempotencyKey, Instant.now());
        if (recordOpt.isPresent()) {
            GatewayIdempotencyRecordEntity record = recordOpt.get();
            log.info("Idempotency hit for key '{}' (request: {})", idempotencyKey, record.getRequestId());
            try {
                ToolExecutionResponse cached = objectMapper.readValue(record.getResponsePayloadJson(), ToolExecutionResponse.class);
                return Optional.of(cached);
            } catch (Exception e) {
                log.warn("Failed to deserialize cached idempotency response payload: {}", e.getMessage());
            }
        }
        return Optional.empty();
    }

    @Transactional
    public void recordExecution(String idempotencyKey, String requestId, String agentId, String userId, String taskId, String toolId, ToolExecutionResponse response, int ttlSeconds) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return;

        try {
            String payloadJson = objectMapper.writeValueAsString(response);
            Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);

            GatewayIdempotencyRecordEntity record = GatewayIdempotencyRecordEntity.builder()
                    .idempotencyKey(idempotencyKey)
                    .requestId(requestId)
                    .agentId(agentId)
                    .userId(userId)
                    .taskId(taskId)
                    .toolId(toolId)
                    .responsePayloadJson(payloadJson)
                    .status(response.status())
                    .expiresAt(expiresAt)
                    .build();

            repository.save(record);
            log.info("Stored idempotency record for key '{}' expiring at {}", idempotencyKey, expiresAt);
        } catch (Exception e) {
            log.error("Failed to store idempotency record for key '{}'", idempotencyKey, e);
        }
    }
}
