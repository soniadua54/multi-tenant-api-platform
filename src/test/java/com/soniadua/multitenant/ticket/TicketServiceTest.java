package com.soniadua.multitenant.ticket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private TicketService ticketService;

    // The whole point of this suite: prove tenant A can never read tenant
    // B's tickets through this service, even by guessing a valid ticket ID.
    // That guarantee lives entirely in the repository query shape
    // (findByIdAndTenantId), so these tests assert the service always calls
    // it with both arguments rather than fetching by ID alone.

    @Test
    void getForTenant_returnsTicket_whenItBelongsToTenant() {
        UUID tenantId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(tenantId, "Broken login", "Users can't sign in");
        when(ticketRepository.findByIdAndTenantId(ticketId, tenantId)).thenReturn(Optional.of(ticket));

        Ticket result = ticketService.getForTenant(tenantId, ticketId);

        assertThat(result.getTitle()).isEqualTo("Broken login");
    }

    @Test
    void getForTenant_throwsNotFound_whenTicketBelongsToDifferentTenant() {
        UUID tenantId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        // Simulates the real isolation case: the ticket exists, just not
        // for this tenant — the repository (scoped by tenantId in its
        // query) reports it as not found rather than leaking that it
        // belongs to someone else.
        when(ticketRepository.findByIdAndTenantId(ticketId, tenantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getForTenant(tenantId, ticketId))
                .isInstanceOf(TicketNotFoundException.class);
    }

    @Test
    void listForTenant_onlyQueriesByTenantId() {
        UUID tenantId = UUID.randomUUID();
        Ticket ticket = new Ticket(tenantId, "Slow dashboard", "Loads take 8s");
        when(ticketRepository.findAllByTenantId(tenantId)).thenReturn(List.of(ticket));

        List<Ticket> result = ticketService.listForTenant(tenantId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTenantId()).isEqualTo(tenantId);
    }

    @Test
    void create_assignsGivenTenantId() {
        UUID tenantId = UUID.randomUUID();
        CreateTicketRequest request = new CreateTicketRequest("New feature request", "Add dark mode");
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket created = ticketService.create(tenantId, request);

        assertThat(created.getTenantId()).isEqualTo(tenantId);
        assertThat(created.getTitle()).isEqualTo("New feature request");
    }
}
