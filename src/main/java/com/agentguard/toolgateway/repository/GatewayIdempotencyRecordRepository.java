package com.agentguard.toolgateway.repository;

import com.agentguard.toolgateway.domain.GatewayIdempotencyRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface GatewayIdempotencyRecordRepository extends JpaRepository<GatewayIdempotencyRecordEntity, String> {
    Optional<GatewayIdempotencyRecordEntity> findByIdempotencyKeyAndExpiresAtAfter(String idempotencyKey, Instant now);
}
