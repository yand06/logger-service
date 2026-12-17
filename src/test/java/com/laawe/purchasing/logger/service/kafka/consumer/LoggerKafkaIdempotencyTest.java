package com.laawe.purchasing.logger.service.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.logger.entity.AuditLog;
import com.laawe.purchasing.logger.repository.AuditLogRepository;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(
        partitions = 1,
        topics = {"system-audit-logs"},
        brokerProperties = {"auto.create.topics.enable=false"}
)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:logger_idempotency_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.kafka.listener.auto-startup=true",
        "spring.kafka.consumer.group-id=logger-idempotency-test-group"
})
class LoggerKafkaIdempotencyTest {

    private static final String CONSUME_TOPIC = "system-audit-logs";

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoSpyBean
    private AuditLogRepository auditLogRepository;

    @Test
    void duplicateLogRequestIsStoredOnce() throws Exception {
        UUID idf = UUID.randomUUID();
        UUID sentinelIdf = UUID.randomUUID();
        String duplicatePayload = objectMapper.writeValueAsString(logRequest(idf));

        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafkaBroker.getBrokersAsString());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        try (Producer<String, String> producer = new KafkaProducer<>(props)) {
            producer.send(new ProducerRecord<>(CONSUME_TOPIC, idf.toString(), duplicatePayload)).get();
            producer.send(new ProducerRecord<>(CONSUME_TOPIC, idf.toString(), duplicatePayload)).get();
            producer.send(new ProducerRecord<>(CONSUME_TOPIC, sentinelIdf.toString(),
                    objectMapper.writeValueAsString(logRequest(sentinelIdf)))).get();
        }

        verify(auditLogRepository, timeout(20000).atLeast(2)).existsByIdf(idf);
        await().atMost(Duration.ofSeconds(20))
                .pollInterval(Duration.ofMillis(100))
                .until(() -> auditLogRepository.existsByIdf(sentinelIdf));

        assertTrue(auditLogRepository.findByIdf(idf).isPresent());
        assertEquals(2, auditLogRepository.count());
        verify(auditLogRepository, times(2)).save(any(AuditLog.class));
    }

    private LogRequest logRequest(UUID idf) {
        return LogRequest.builder()
                .auditLogIdf(idf)
                .auditLogServiceName("AUTH-SERVICE")
                .auditLogAction("USER_LOGIN_SUCCESS")
                .auditLogDescription("duplicate check")
                .auditLogChangedAt(LocalDateTime.of(2026, 12, 17, 10, 0))
                .build();
    }
}
