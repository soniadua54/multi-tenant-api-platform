package com.soniadua.multitenant.tenant;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tenants")
public class Tenant {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TenantStatus status = TenantStatus.ACTIVE;

    // Requests-per-minute budget for this tenant. Kept per-tenant (not a
    // global constant) because a real platform charges different tiers
    // different throughput — this is the field that makes the rate limiter
    // multi-tenant-aware rather than a single hardcoded limit for everyone.
    @Column(name = "requests_per_minute", nullable = false)
    private int requestsPerMinute = 60;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Tenant() {
        // JPA
    }

    public Tenant(String slug, String name, int requestsPerMinute) {
        this.slug = slug;
        this.name = name;
        this.requestsPerMinute = requestsPerMinute;
    }

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public TenantStatus getStatus() {
        return status;
    }

    public void setStatus(TenantStatus status) {
        this.status = status;
    }

    public int getRequestsPerMinute() {
        return requestsPerMinute;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
