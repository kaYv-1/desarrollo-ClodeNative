package cl.duoc.pedidos360.observability;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.MDC;

public final class CorrelationIdContext implements AutoCloseable {

    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private final String previousId;

    private CorrelationIdContext(String correlationId) {
        previousId = MDC.get(MDC_KEY);
        MDC.put(MDC_KEY, correlationId);
    }

    public static CorrelationIdContext open(Object candidate) {
        return new CorrelationIdContext(normalize(candidate));
    }

    public static String currentOrCreate(String fallback) {
        String current = MDC.get(MDC_KEY);
        if (isSafe(current)) {
            return current;
        }

        return isSafe(fallback) ? fallback : UUID.randomUUID().toString();
    }

    public static String current() {
        return MDC.get(MDC_KEY);
    }

    @Override
    public void close() {
        if (previousId == null) {
            MDC.remove(MDC_KEY);
        } else {
            MDC.put(MDC_KEY, previousId);
        }
    }

    private static String normalize(Object candidate) {
        String value = candidate instanceof String string
            ? string
            : candidate instanceof byte[] bytes
                ? new String(bytes, StandardCharsets.UTF_8)
                : null;
        return isSafe(value) ? value : UUID.randomUUID().toString();
    }

    private static boolean isSafe(String candidate) {
        return candidate != null && SAFE_ID.matcher(candidate).matches();
    }
}
