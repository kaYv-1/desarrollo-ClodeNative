package cl.duoc.pedidos360.observability;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void propagatesValidRequestIdToLogsAndResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdContext.HEADER_NAME, "request-42");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
            assertEquals("request-42", MDC.get(CorrelationIdContext.MDC_KEY))
        );

        assertEquals("request-42", response.getHeader(CorrelationIdContext.HEADER_NAME));
        assertNull(MDC.get(CorrelationIdContext.MDC_KEY));
    }

    @Test
    void replacesInvalidRequestIdWithGeneratedUuid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdContext.HEADER_NAME, "bad\r\nX-Injected: true");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
            assertTrue(MDC.get(CorrelationIdContext.MDC_KEY).matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
            ))
        );

        assertTrue(response.getHeader(CorrelationIdContext.HEADER_NAME).matches(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
        ));
        assertNull(MDC.get(CorrelationIdContext.MDC_KEY));
    }
}
