package cl.duoc.pedidos360.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import cl.duoc.pedidos360.observability.CorrelationIdContext;

@Component
public class OrdenCreadaPublisher {

    private static final Logger logger = LoggerFactory.getLogger(OrdenCreadaPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final RabbitMessagingProperties properties;

    public OrdenCreadaPublisher(RabbitTemplate rabbitTemplate, RabbitMessagingProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publicarOrdenCreada(OrdenCreadaEvent event) {
        String correlationId = CorrelationIdContext.currentOrCreate("order-" + event.ordenId());
        publicar(event, properties.notificationsRoutingKey(), "notificaciones", correlationId);
        publicar(event, properties.ticketsRoutingKey(), "tickets", correlationId);
        publicar(event, properties.documentsRoutingKey(), "documentos", correlationId);
    }

    private void publicar(OrdenCreadaEvent event, String routingKey, String tarea, String correlationId) {
        try {
            rabbitTemplate.convertAndSend(
                properties.ordersExchange(),
                routingKey,
                event,
                message -> {
                    message.getMessageProperties().setHeader(
                        CorrelationIdContext.HEADER_NAME,
                        correlationId
                    );
                    return message;
                }
            );
            logger.info(
                "Tarea de {} publicada. ordenId={}, correlationId={}",
                tarea,
                event.ordenId(),
                correlationId
            );
        } catch (AmqpException exception) {
            logger.error(
                "No se pudo publicar la tarea de {}. ordenId={}, correlationId={}",
                tarea,
                event.ordenId(),
                correlationId,
                exception
            );
        }
    }
}
