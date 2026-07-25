package com.soniadua.multitenant.tenant;

import java.time.Instant;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String slug,
        String name,
        TenantStatus status,
        int requestsPerMinute,
        Instant createdAt
) {
    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(
                tenant.getId(),
                tenant.getSlug(),
                tenant.getName(),
                tenant.getStatus(),
                tenant.getRequestsPerMinute(),
                tenant.getCreatedAt()
        );
    }
}
