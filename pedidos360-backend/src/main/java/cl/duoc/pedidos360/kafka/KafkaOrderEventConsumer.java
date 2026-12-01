package cl.duoc.pedidos360.kafka;

import cl.duoc.pedidos360.messaging.OrdenCreadaEvent;
import cl.duoc.pedidos360.observability.CorrelationIdContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KafkaOrderEventConsumer {

    private static final Logger logger = LoggerFactory.getLogger(KafkaOrderEventConsumer.class);

    @KafkaListener(
        topics = "${app.kafka.order-created-topic}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void process(
        OrdenCreadaEvent event,
        @Header(name = CorrelationIdContext.HEADER_NAME, required = false) Object correlationId
    ) {
        try (CorrelationIdContext ignored = CorrelationIdContext.open(correlationId)) {
            if (event == null || event.ordenId() == null || event.total() == null) {
                logger.error(
                    "El evento Kafka de orden no contiene los datos requeridos. correlationId={}",
                    CorrelationIdContext.current()
                );
                throw new IllegalArgumentException("El evento Kafka de orden no contiene los datos requeridos.");
            }

            logger.info(
                "Evento Kafka de orden procesado. ordenId={}, total={}, correlationId={}",
                event.ordenId(),
                event.total(),
                CorrelationIdContext.current()
            );
        }
    }
}
