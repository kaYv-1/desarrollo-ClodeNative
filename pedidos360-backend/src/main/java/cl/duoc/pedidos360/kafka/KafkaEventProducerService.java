package cl.duoc.pedidos360.kafka;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import cl.duoc.pedidos360.messaging.OrdenCreadaEvent;
import cl.duoc.pedidos360.observability.CorrelationIdContext;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KafkaEventProducerService {

    private static final Logger logger = LoggerFactory.getLogger(KafkaEventProducerService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaMessagingProperties properties;

    public CompletableFuture<?> publishOrderCreated(OrdenCreadaEvent event) {
        return publish(event, properties.orderCreatedTopic());
    }

    public CompletableFuture<?> publishOrderNotification(OrdenCreadaEvent event) {
        return publish(event, properties.orderNotificationTopic());
    }

    private CompletableFuture<?> publish(OrdenCreadaEvent event, String topic) {
        if (event == null || event.ordenId() == null) {
            throw new IllegalArgumentException("El evento Kafka requiere un identificador de orden.");
        }

        String correlationId = CorrelationIdContext.currentOrCreate("order-" + event.ordenId());
        ProducerRecord<String, Object> record = new ProducerRecord<>(
            topic,
            null,
            null,
            event.ordenId().toString(),
            event,
            List.of(new RecordHeader(
                CorrelationIdContext.HEADER_NAME,
                correlationId.getBytes(StandardCharsets.UTF_8)
            ))
        );

        return kafkaTemplate.send(record).whenComplete((result, error) -> {
            if (error == null) {
                logger.info(
                    "Evento Kafka publicado. ordenId={}, topic={}, correlationId={}",
                    event.ordenId(),
                    topic,
                    correlationId
                );
            } else {
                logger.error(
                    "No se pudo publicar el evento Kafka. ordenId={}, topic={}, correlationId={}",
                    event.ordenId(),
                    topic,
                    correlationId,
                    error
                );
            }
        });
    }
}
