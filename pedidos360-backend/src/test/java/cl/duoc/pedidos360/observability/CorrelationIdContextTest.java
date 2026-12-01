package cl.duoc.pedidos360.observability;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CorrelationIdContextTest {

    @Test
    void usesFallbackWithoutLeakingMdcState() {
        assertEquals("order-42", CorrelationIdContext.currentOrCreate("order-42"));
        assertNull(CorrelationIdContext.current());
    }

    @Test
    void acceptsUtf8MessagingHeader() {
        try (CorrelationIdContext ignored = CorrelationIdContext.open(
            "message-17".getBytes(StandardCharsets.UTF_8)
        )) {
            assertEquals("message-17", CorrelationIdContext.current());
        }
    }

    @Test
    void restoresPreviousContextAfterNestedMessageProcessing() {
        MDC.put(CorrelationIdContext.MDC_KEY, "request-42");

        try {
            try (CorrelationIdContext ignored = CorrelationIdContext.open("message-17")) {
                assertEquals("message-17", CorrelationIdContext.current());
            }

            assertEquals("request-42", CorrelationIdContext.current());
        } finally {
            MDC.remove(CorrelationIdContext.MDC_KEY);
        }
    }
}
