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

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class LoggerConsumerService {

    private final AuditLogRepository auditLogRepository;

    @KafkaListener(
            topics = "${request-topic.create-log-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consumeLog(LogRequest logRequest) {
        log.info("RECEIVING AN EVENT LOG FROM SERVICE --- [{}] FOR ACTION --- [{}]",
                logRequest.getAuditLogServiceName(), logRequest.getAuditLogAction());

        try {
            AuditLog auditLog = mapToEntity(logRequest);
            auditLogRepository.save(auditLog);

            log.debug("LOG SUCCESSFULLY PROCESSED AND SAVED --- {}", logRequest.getAuditLogIdf());

        } catch (Exception e) {
            log.error("FAILED TO PROCESS EVENT LOG ID --- {}. ERROR --- {}",
                    logRequest.getAuditLogIdf(), e.getMessage());
            throw e;
        }
    }

    /**
     * Private helper method khusus untuk menangani logika transformasi data.
     * Memisahkan tanggung jawab mapping dari logika konsumsi event.
     */
    private AuditLog mapToEntity(LogRequest request) {
        AuditLog auditLog = AuditLog.builder()
                .idf(request.getAuditLogIdf())
                .serviceName(request.getAuditLogServiceName())
                .action(request.getAuditLogAction())
                .entityName(request.getAuditLogTableName())
                .entityId(request.getAuditLogRecordIdf() != null ? request.getAuditLogRecordIdf().toString() : null)
                .username(request.getAuditLogUsername())
                .ipAddress(request.getAuditLogIpAddress())
                .userAgent(request.getAuditLogUserAgent())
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

    /**
     * Helper method untuk memetakan perubahan field tunggal menjadi entitas AuditLogDetail.
     */
    private AuditLogDetail mapToDetailEntity(AuditLog parentLog, String fieldName, Object oldValue, Object newValue) {
        return AuditLogDetail.builder()
                .auditLog(parentLog)
                .fieldName(fieldName)
                .oldValue(oldValue != null ? oldValue.toString() : null)
                .newValue(newValue != null ? newValue.toString() : null)
                .build();
    }
}
