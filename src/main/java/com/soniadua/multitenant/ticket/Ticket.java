package com.soniadua.multitenant.ticket;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue
    private UUID id;

    // No JPA relationship to Tenant on purpose — tenant isolation here is
    // enforced entirely at the query layer (every repository method takes
    // tenantId explicitly, see TicketRepository) rather than relying on a
    // mapped association that a future dev could accidentally bypass with
    // a raw findAll(). A plain column is the isolation boundary, and every
    // access path is required to filter on it.
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Ticket() {
        // JPA
    }

    public Ticket(UUID tenantId, String title, String description) {
        this.tenantId = tenantId;
        this.title = title;
        this.description = description;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
