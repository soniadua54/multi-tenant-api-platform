package com.soniadua.multitenant.tracing;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Registered as a plain servlet filter (see WebConfig), not inside the
 * Spring Security chain, deliberately — it needs to run on every request
 * including ones that fail authentication, so an auth-rejected request
 * still gets a trace ID in its logs and its 401/403 response. If this were
 * registered only inside the security filter chain, unauthenticated
 * requests would be invisible to log correlation exactly when you need
 * them most (someone's token isn't working).
 */
public class TraceIdFilter extends OncePerRequestFilter {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String traceId = request.getHeader(TRACE_ID_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }
        MDC.put(MDC_KEY, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // Always clear — this thread gets reused from a pool for the
            // next unrelated request, and a leaked MDC value would bleed
            // this request's trace ID into a different request's logs.
            MDC.remove(MDC_KEY);
        }
    }
}
