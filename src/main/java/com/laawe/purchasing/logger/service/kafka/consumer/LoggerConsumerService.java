package com.laawe.purchasing.logger.service.kafka.consumer;

import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.logger.entity.AuditLog;
import com.laawe.purchasing.logger.entity.AuditLogDetail;
import com.laawe.purchasing.logger.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class LoggerConsumerService {

    private final AuditLogRepository auditLogRepository;

    @KafkaListener(
            topics = "${request-topic.create-log-topic}",
            groupId = "${spring.kafka.consumer.group-id}",
            autoStartup = "${spring.kafka.listener.auto-startup:true}"
    )
    @Transactional
    public void consumeLog(LogRequest logRequest) {
        log.info("RECEIVING AN EVENT LOG FROM SERVICE --- [{}] FOR ACTION --- [{}]",
                logRequest.getAuditLogServiceName(), logRequest.getAuditLogAction());

        if (logRequest.getAuditLogIdf() != null && auditLogRepository.existsByIdf(logRequest.getAuditLogIdf())) {
            log.debug("SKIPPING DUPLICATE EVENT LOG ID --- {}", logRequest.getAuditLogIdf());
            return;
        }

        try {
            AuditLog auditLog = mapToEntity(logRequest);
            auditLogRepository.save(auditLog);

            log.debug("LOG SUCCESSFULLY PROCESSED AND SAVED --- {}", auditLog.getIdf());
        } catch (Exception e) {
            log.error("FAILED TO PROCESS EVENT LOG ID --- {}. ERROR --- {}",
                    logRequest.getAuditLogIdf(), e.getMessage());
            throw e;
        }
    }

    private AuditLog mapToEntity(LogRequest request) {
        UUID idf = request.getAuditLogIdf() != null ? request.getAuditLogIdf() : UUID.randomUUID();
        LocalDateTime createdAt = request.getAuditLogChangedAt() != null
                ? request.getAuditLogChangedAt()
                : LocalDateTime.now();

        AuditLog auditLog = AuditLog.builder()
                .idf(idf)
                .serviceName(request.getAuditLogServiceName())
                .action(request.getAuditLogAction())
                .entityName(request.getAuditLogTableName())
                .entityId(request.getAuditLogRecordIdf() != null ? request.getAuditLogRecordIdf().toString() : null)
                .description(request.getAuditLogDescription())
                .username(request.getAuditLogUsername())
                .ipAddress(request.getAuditLogIpAddress())
                .userAgent(request.getAuditLogUserAgent())
                .createdAt(createdAt)
                .build();

        Map<String, Object> oldData = request.getAuditLogOldData();
        Map<String, Object> newData = request.getAuditLogNewData();

        if (oldData != null || newData != null) {
            Set<String> fields = new HashSet<>();
            if (oldData != null) fields.addAll(oldData.keySet());
            if (newData != null) fields.addAll(newData.keySet());

            for (String fieldName : fields) {
                Object oldValue = oldData != null ? oldData.get(fieldName) : null;
                Object newValue = newData != null ? newData.get(fieldName) : null;
                AuditLogDetail detail = mapToDetailEntity(auditLog, fieldName, oldValue, newValue);
                auditLog.getDetails().add(detail);
            }
        }
        return auditLog;
    }

    private AuditLogDetail mapToDetailEntity(AuditLog parentLog, String fieldName, Object oldValue, Object newValue) {
        return AuditLogDetail.builder()
                .auditLog(parentLog)
                .fieldName(fieldName)
                .oldValue(oldValue != null ? oldValue.toString() : null)
                .newValue(newValue != null ? newValue.toString() : null)
                .build();
    }
}
