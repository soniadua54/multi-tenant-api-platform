package com.soniadua.multitenant.config;

import com.soniadua.multitenant.ratelimit.RateLimitFilter;
import com.soniadua.multitenant.ratelimit.RateLimiterService;
import com.soniadua.multitenant.tenant.TenantService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            RateLimiterService rateLimiterService,
            TenantService tenantService
    ) throws Exception {
        http
                // Stateless JWT API — no login form, no CSRF token to manage,
                // and no server-side session to keep in sync across replicas.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Onboarding uses its own static-key check inside the
                        // controller (see TenantAdminController) instead of the
                        // per-tenant JWT flow, since a brand-new tenant has no
                        // token yet. permitAll() here just means "don't require
                        // a JWT for this path" — the controller still enforces
                        // its own auth.
                        .requestMatchers("/api/admin/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}))
                .addFilterAfter(
                        new RateLimitFilter(rateLimiterService, tenantService),
                        BearerTokenAuthenticationFilter.class
                );

        return http.build();
    }
}
