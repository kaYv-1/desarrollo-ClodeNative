package cl.duoc.pedidos360.observability;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        try (CorrelationIdContext ignored = CorrelationIdContext.open(
            request.getHeader(CorrelationIdContext.HEADER_NAME)
        )) {
            response.setHeader(CorrelationIdContext.HEADER_NAME, CorrelationIdContext.current());
            filterChain.doFilter(request, response);
        }
    }
}
