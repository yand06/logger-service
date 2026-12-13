package com.laawe.purchasing.logger.service.kafka.consumer;

import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.logger.entity.AuditLog;
import com.laawe.purchasing.logger.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoggerConsumerServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private LoggerConsumerService loggerConsumerService;

    @Test
    void consumeLogMapsDescriptionTimestampAndDetails() {
        UUID eventId = UUID.randomUUID();
        LocalDateTime eventTime = LocalDateTime.of(2026, 12, 12, 10, 0);
        LogRequest request = LogRequest.builder()
                .auditLogIdf(eventId)
                .auditLogServiceName("AUTH-SERVICE")
                .auditLogAction("USER_LOGIN_SUCCESS")
                .auditLogDescription("User logged in cleanly")
                .auditLogChangedAt(eventTime)
                .auditLogOldData(Map.of("status", "INACTIVE"))
                .auditLogNewData(Map.of("status", "ACTIVE"))
                .build();

        when(auditLogRepository.existsByIdf(eventId)).thenReturn(false);

        loggerConsumerService.consumeLog(request);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertEquals(eventId, saved.getIdf());
        assertEquals("User logged in cleanly", saved.getDescription());
        assertEquals(eventTime, saved.getCreatedAt());
        assertEquals(1, saved.getDetails().size());
        assertEquals("status", saved.getDetails().get(0).getFieldName());
    }

    @Test
    void consumeLogSkipsDuplicateEventId() {
        UUID eventId = UUID.randomUUID();
        LogRequest request = LogRequest.builder()
                .auditLogIdf(eventId)
                .auditLogServiceName("AUTH-SERVICE")
                .auditLogAction("USER_LOGIN_SUCCESS")
                .build();

        when(auditLogRepository.existsByIdf(eventId)).thenReturn(true);

        loggerConsumerService.consumeLog(request);

        verify(auditLogRepository, never()).save(any());
    }
}
