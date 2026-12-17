package com.laawe.purchasing.logger.service.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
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
        "spring.kafka.listener.auto-startup=true",
        "spring.kafka.consumer.group-id=logger-idempotency-test-group"
})
class LoggerKafkaIdempotencyTest {

    private static final String CONSUME_TOPIC = "system-audit-logs";

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @MockitoSpyBean
    private AuditLogRepository auditLogRepository;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Test
    void duplicateLogRequestIsStoredOnce() throws Exception {
        UUID idf = UUID.randomUUID();
        UUID sentinelIdf = UUID.randomUUID();
        String duplicatePayload = objectMapper.writeValueAsString(logRequest(idf));

        publish(idf.toString(), duplicatePayload);
        publish(idf.toString(), duplicatePayload);
        publish(sentinelIdf.toString(), objectMapper.writeValueAsString(logRequest(sentinelIdf)));

        verify(auditLogRepository, timeout(20000).times(2)).existsByIdf(idf);
        waitUntil(() -> auditLogRepository.existsByIdf(sentinelIdf));

        assertTrue(auditLogRepository.findByIdf(idf).isPresent());
        assertEquals(2, auditLogRepository.count());
        verify(auditLogRepository, times(2)).save(any(AuditLog.class));
    }

    private void publish(String key, String payload) {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafkaBroker.getBrokersAsString());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        try (Producer<String, String> producer = new KafkaProducer<>(props)) {
            producer.send(new ProducerRecord<>(CONSUME_TOPIC, key, payload));
            producer.flush();
        }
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

    private void waitUntil(BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + 20000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        fail("Condition not met within timeout");
    }
}
