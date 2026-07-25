package com.soniadua.multitenant.ticket;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public Ticket create(UUID tenantId, CreateTicketRequest request) {
        Ticket ticket = new Ticket(tenantId, request.title(), request.description());
        return ticketRepository.save(ticket);
    }

    public List<Ticket> listForTenant(UUID tenantId) {
        return ticketRepository.findAllByTenantId(tenantId);
    }

    public Ticket getForTenant(UUID tenantId, UUID ticketId) {
        return ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));
    }
}
