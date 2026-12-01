package cl.duoc.pedidos360.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import cl.duoc.pedidos360.observability.CorrelationIdContext;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrdenCreadaPublisherTest {

    @Test
    void publicaUnaTareaEnCadaRoutingKeyConfigurada() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitMessagingProperties properties = mock(RabbitMessagingProperties.class);
        when(properties.ordersExchange()).thenReturn("pedidos360.orders");
        when(properties.notificationsRoutingKey()).thenReturn("order.created.notifications");
        when(properties.ticketsRoutingKey()).thenReturn("order.created.tickets");
        when(properties.documentsRoutingKey()).thenReturn("order.created.documents");

        OrdenCreadaPublisher publisher = new OrdenCreadaPublisher(rabbitTemplate, properties);
        OrdenCreadaEvent event = new OrdenCreadaEvent(
            42L,
            new BigDecimal("12500.00"),
            LocalDateTime.now()
        );

        try (CorrelationIdContext ignored = CorrelationIdContext.open("trace-42")) {
            publisher.publicarOrdenCreada(event);
        }

        org.mockito.ArgumentCaptor<MessagePostProcessor> processors =
            org.mockito.ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(
            eq("pedidos360.orders"),
            eq("order.created.notifications"),
            eq(event),
            processors.capture()
        );
        verify(rabbitTemplate).convertAndSend(
            eq("pedidos360.orders"),
            eq("order.created.tickets"),
            eq(event),
            processors.capture()
        );
        verify(rabbitTemplate).convertAndSend(
            eq("pedidos360.orders"),
            eq("order.created.documents"),
            eq(event),
            processors.capture()
        );
        List<MessagePostProcessor> captured = processors.getAllValues();
        assertEquals(3, captured.size());
        for (MessagePostProcessor processor : captured) {
            Message message = processor.postProcessMessage(new Message(new byte[0], new MessageProperties()));
            assertEquals(
                "trace-42",
                message.getMessageProperties().getHeader(CorrelationIdContext.HEADER_NAME)
            );
        }
    }
}
