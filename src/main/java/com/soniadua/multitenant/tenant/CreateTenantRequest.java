package com.soniadua.multitenant.tenant;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateTenantRequest(
        @NotBlank
        String name,

        // Slug becomes the tenant_id claim's human-readable counterpart in
        // logs/URLs. Restricted to lowercase/digits/hyphen so it's safe to
        // use directly in Redis keys and log lines without escaping.
        @NotBlank
        @Pattern(regexp = "^[a-z0-9-]{3,40}$", message = "slug must be 3-40 chars, lowercase letters/digits/hyphens only")
        String slug,

        @Min(value = 1, message = "requestsPerMinute must be at least 1")
        Integer requestsPerMinute
) {
}
