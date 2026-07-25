package com.soniadua.multitenant.tenant;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/**
 * Single place that knows how tenant identity is encoded in the JWT. Every
 * caller — controllers and the rate-limit filter alike — goes through this
 * instead of each re-implementing "read the tenant_id claim, parse it,
 * decide what happens if it's missing." One custom claim name to change
 * later (e.g. once real Auth0 Actions are wired up) instead of N call sites.
 */
public final class JwtTenantResolver {

    public static final String TENANT_CLAIM = "tenant_id";

    private JwtTenantResolver() {
    }

    public static UUID resolve(Jwt jwt) {
        String raw = jwt.getClaimAsString(TENANT_CLAIM);
        if (raw == null || raw.isBlank()) {
            throw new MissingTenantClaimException();
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw new MissingTenantClaimException();
        }
    }
}
