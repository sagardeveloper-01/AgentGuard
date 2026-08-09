package com.agentguard.audit.repository;

import com.agentguard.audit.domain.AuditLedgerEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuditLedgerEntryRepository extends JpaRepository<AuditLedgerEntryEntity, Long> {
    Optional<AuditLedgerEntryEntity> findTopByOrderByAuditIdDesc();
    List<AuditLedgerEntryEntity> findByTaskIdOrderByAuditIdAsc(String taskId);
    List<AuditLedgerEntryEntity> findByAgentIdOrderByAuditIdDesc(String agentId);

    @Query("SELECT COUNT(a) FROM AuditLedgerEntryEntity a WHERE a.decision = :decision")
    long countByDecision(String decision);
}
