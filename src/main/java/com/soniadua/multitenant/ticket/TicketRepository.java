package com.soniadua.multitenant.ticket;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    // Every read/write method takes tenantId explicitly — see the comment
    // on Ticket.tenantId for why this is the isolation boundary instead of
    // a JPA @ManyToOne relationship.
    List<Ticket> findAllByTenantId(UUID tenantId);

    Optional<Ticket> findByIdAndTenantId(UUID id, UUID tenantId);
}
