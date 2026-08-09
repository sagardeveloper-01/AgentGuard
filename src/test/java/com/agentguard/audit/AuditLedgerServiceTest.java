package com.agentguard.audit;

import com.agentguard.audit.domain.AuditLedgerEntryEntity;
import com.agentguard.audit.repository.AuditLedgerEntryRepository;
import com.agentguard.audit.service.AuditLedgerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditLedgerServiceTest {

    @Mock
    private AuditLedgerEntryRepository auditLedgerEntryRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private AuditLedgerService auditLedgerService;

    @BeforeEach
    void setUp() {
        auditLedgerService = new AuditLedgerService(auditLedgerEntryRepository, Optional.empty(), objectMapper);
    }

    @Test
    void testRecordAuditEntryHashesCorrectly() {
        when(auditLedgerEntryRepository.findTopByOrderByAuditIdDesc()).thenReturn(Optional.empty());
        when(auditLedgerEntryRepository.save(any(AuditLedgerEntryEntity.class)))
                .thenAnswer(i -> i.getArgument(0));

        AuditLedgerEntryEntity entry = auditLedgerService.recordAuditEntry(
                "agent-1", "user-1", "task-1", "READ_DB", "QUERY", "ALLOW", 0.1, Map.of("detail", "test"));

        assertNotNull(entry.getEntryHash());
        assertEquals(64, entry.getEntryHash().length());
        assertEquals("0000000000000000000000000000000000000000000000000000000000000000", entry.getPreviousHash());
        assertEquals("ALLOW", entry.getDecision());

        ArgumentCaptor<AuditLedgerEntryEntity> captor = ArgumentCaptor.forClass(AuditLedgerEntryEntity.class);
        verify(auditLedgerEntryRepository).save(captor.capture());
        assertEquals(entry.getEntryHash(), captor.getValue().getEntryHash());
    }
}
