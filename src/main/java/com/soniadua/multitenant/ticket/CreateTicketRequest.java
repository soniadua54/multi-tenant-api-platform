package com.soniadua.multitenant.ticket;

import jakarta.validation.constraints.NotBlank;

public record CreateTicketRequest(
        @NotBlank String title,
        String description
) {
}
