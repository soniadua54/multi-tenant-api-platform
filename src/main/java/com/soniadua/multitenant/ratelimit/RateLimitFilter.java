package com.soniadua.multitenant.ratelimit;

import com.soniadua.multitenant.tenant.JwtTenantResolver;
import com.soniadua.multitenant.tenant.Tenant;
import com.soniadua.multitenant.tenant.TenantService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Registered inside the Spring Security filter chain, AFTER JWT
 * authentication runs (see SecurityConfig) — it needs SecurityContextHolder
 * to already hold the authenticated Jwt so it can read the tenant claim and
 * look up that tenant's per-minute budget. Requests with no JWT principal
 * (the admin onboarding endpoint, which uses a static API key instead) pass
 * through untouched — rate limiting only applies to tenant-scoped traffic.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiterService;
    private final TenantService tenantService;

    public RateLimitFilter(RateLimiterService rateLimiterService, TenantService tenantService) {
        this.rateLimiterService = rateLimiterService;
        this.tenantService = tenantService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            filterChain.doFilter(request, response);
            return;
        }

        UUID tenantId;
        try {
            tenantId = JwtTenantResolver.resolve(jwt);
        } catch (RuntimeException e) {
            // Malformed/missing tenant claim is an auth-shape problem, not
            // a rate-limit decision — let it fall through to the normal
            // controller/exception-handling path rather than mask it as 429.
            filterChain.doFilter(request, response);
            return;
        }

        Tenant tenant = tenantService.getById(tenantId);
        boolean allowed = rateLimiterService.allow(tenantId, tenant.getRequestsPerMinute());

        if (!allowed) {
            response.setStatus(429); // 429 Too Many Requests
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":\"rate_limit_exceeded\",\"message\":\"Too many requests for this tenant\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
