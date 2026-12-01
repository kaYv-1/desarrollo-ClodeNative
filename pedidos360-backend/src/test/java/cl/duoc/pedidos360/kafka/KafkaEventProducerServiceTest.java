package cl.duoc.pedidos360.kafka;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import cl.duoc.pedidos360.messaging.OrdenCreadaEvent;
import cl.duoc.pedidos360.observability.CorrelationIdContext;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KafkaEventProducerServiceTest {

    private KafkaTemplate<String, Object> kafkaTemplate;
    private KafkaEventProducerService producerService;

    @BeforeEach
    void setUp() {
        kafkaTemplate = mock(KafkaTemplate.class);
        KafkaMessagingProperties properties = new KafkaMessagingProperties(
            "orders.created",
            "orders.notifications",
            "notifications-group",
            3,
            (short) 3,
            604800000L,
            "delete"
        );
        producerService = new KafkaEventProducerService(kafkaTemplate, properties);
        when(kafkaTemplate.send(any(ProducerRecord.class)))
            .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));
    }

    @Test
    void publishesOrderToCreatedTopic() {
        OrdenCreadaEvent event = event();

        try (CorrelationIdContext ignored = CorrelationIdContext.open("trace-42")) {
            producerService.publishOrderCreated(event);
        }

        var record = captureSentRecord();
        assertEquals("orders.created", record.topic());
        assertEquals("42", record.key());
        assertEquals(event, record.value());
        assertArrayEquals(
            "trace-42".getBytes(StandardCharsets.UTF_8),
            record.headers().lastHeader(CorrelationIdContext.HEADER_NAME).value()
        );
    }

    @Test
    void publishesOrderToNotificationTopic() {
        OrdenCreadaEvent event = event();

        try (CorrelationIdContext ignored = CorrelationIdContext.open("trace-42")) {
            producerService.publishOrderNotification(event);
        }

        var record = captureSentRecord();
        assertEquals("orders.notifications", record.topic());
        assertEquals("42", record.key());
        assertEquals(event, record.value());
        assertArrayEquals(
            "trace-42".getBytes(StandardCharsets.UTF_8),
            record.headers().lastHeader(CorrelationIdContext.HEADER_NAME).value()
        );
    }

    @Test
    void rejectsEventsWithoutOrderId() {
        assertThrows(IllegalArgumentException.class,
            () -> producerService.publishOrderCreated(new OrdenCreadaEvent(null, BigDecimal.TEN, LocalDateTime.now())));
    }

    private OrdenCreadaEvent event() {
        return new OrdenCreadaEvent(42L, BigDecimal.TEN, LocalDateTime.now());
    }

    private ProducerRecord<?, ?> captureSentRecord() {
        org.mockito.ArgumentCaptor<ProducerRecord> captor =
            org.mockito.ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());
        return captor.getValue();
    }
}
