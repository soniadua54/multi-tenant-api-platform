package com.soniadua.multitenant.ticket;

import com.soniadua.multitenant.tenant.JwtTenantResolver;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTicketRequest request
    ) {
        UUID tenantId = JwtTenantResolver.resolve(jwt);
        Ticket ticket = ticketService.create(tenantId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TicketResponse.from(ticket));
    }

    @GetMapping
    public List<TicketResponse> list(@AuthenticationPrincipal Jwt jwt) {
        UUID tenantId = JwtTenantResolver.resolve(jwt);
        return ticketService.listForTenant(tenantId).stream()
                .map(TicketResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public TicketResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UUID tenantId = JwtTenantResolver.resolve(jwt);
        return TicketResponse.from(ticketService.getForTenant(tenantId, id));
    }
}
