package cl.duoc.pedidos360.messaging;

import java.io.IOException;

import cl.duoc.pedidos360.observability.CorrelationIdContext;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class OrdenTicketConsumer {

    private static final Logger logger = LoggerFactory.getLogger(OrdenTicketConsumer.class);

    @RabbitListener(queues = "${app.messaging.tickets-queue}")
    public void procesarTicket(
        OrdenCreadaEvent event,
        Channel channel,
        @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag,
        @Header(name = CorrelationIdContext.HEADER_NAME, required = false) Object correlationId
    ) throws IOException {
        try (CorrelationIdContext ignored = CorrelationIdContext.open(correlationId)) {
            try {
                validar(event);
                logger.info(
                    "Solicitud de generación de ticket procesada. ordenId={}, correlationId={}",
                    event.ordenId(),
                    CorrelationIdContext.current()
                );
                channel.basicAck(deliveryTag, false);
            } catch (RuntimeException exception) {
                logger.error(
                    "No se pudo procesar el ticket; se enviará a la DLQ. correlationId={}",
                    CorrelationIdContext.current(),
                    exception
                );
                channel.basicNack(deliveryTag, false, false);
            }
        }
    }

    private void validar(OrdenCreadaEvent event) {
        if (event == null || event.ordenId() == null || event.total() == null) {
            throw new IllegalArgumentException("El evento de orden no contiene los datos requeridos.");
        }
    }
}
