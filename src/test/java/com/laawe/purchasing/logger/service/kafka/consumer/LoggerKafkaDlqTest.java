package com.laawe.purchasing.logger.service.kafka.consumer;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(
        partitions = 1,
        topics = {"system-audit-logs", "system-audit-logs-dlt"},
        brokerProperties = {"auto.create.topics.enable=false"}
)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:logger_dlq_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.kafka.listener.auto-startup=true",
        "spring.kafka.consumer.group-id=logger-dlq-test-group"
})
class LoggerKafkaDlqTest {

    private static final String CONSUME_TOPIC = "system-audit-logs";
    private static final String DEAD_LETTER_TOPIC = "system-audit-logs-dlt";

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Test
    void malformedJsonLandsInDeadLetterTopic() throws Exception {
        Map<String, Object> producerProps = new HashMap<>();
        producerProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafkaBroker.getBrokersAsString());
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        try (Producer<String, String> producer = new KafkaProducer<>(producerProps)) {
            producer.send(new ProducerRecord<>(CONSUME_TOPIC, "poisoned", "NOT-A-JSON-PAYLOAD{{{")).get();
        }

        Map<String, Object> consumerProps = new HashMap<>();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafkaBroker.getBrokersAsString());
        consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "logger-dlt-assert-group");
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);

        try (Consumer<String, byte[]> consumer =
                     new DefaultKafkaConsumerFactory<>(consumerProps,
                             new StringDeserializer(), new ByteArrayDeserializer()).createConsumer()) {
            embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, DEAD_LETTER_TOPIC);
            ConsumerRecord<String, byte[]> record =
                    KafkaTestUtils.getSingleRecord(consumer, DEAD_LETTER_TOPIC, Duration.ofSeconds(30));

            assertEquals("poisoned", record.key());
            assertTrue(record.value() != null && record.value().length > 0);

            Header originalTopicHeader = record.headers().lastHeader(KafkaHeaders.DLT_ORIGINAL_TOPIC);
            assertNotNull(originalTopicHeader, "DLT original topic header missing");
            assertEquals(CONSUME_TOPIC,
                    new String(originalTopicHeader.value(), StandardCharsets.UTF_8));
            assertNotNull(record.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_MESSAGE),
                    "DLT exception message header missing");
        }
    }
}
