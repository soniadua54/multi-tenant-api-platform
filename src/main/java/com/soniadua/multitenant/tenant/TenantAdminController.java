package com.soniadua.multitenant.tenant;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Tenant onboarding is deliberately NOT behind the per-tenant JWT flow —
 * a brand-new tenant doesn't have a token yet, because nothing has issued
 * one for them. Real platforms gate this behind an internal admin service
 * or the identity provider's management API (e.g. an Auth0 Management API
 * call that provisions the tenant_id custom claim for that org's users).
 * For this scaffold, a static admin API key is the stand-in — good enough
 * to demonstrate the onboarding flow without standing up a second auth path.
 */
@RestController
@RequestMapping("/api/admin/tenants")
public class TenantAdminController {

    private final TenantService tenantService;
    private final String adminApiKey;

    public TenantAdminController(
            TenantService tenantService,
            @Value("${platform.admin-api-key}") String adminApiKey
    ) {
        this.tenantService = tenantService;
        this.adminApiKey = adminApiKey;
    }

    @PostMapping
    public ResponseEntity<TenantResponse> onboard(
            @RequestHeader("X-Admin-Api-Key") String providedKey,
            @Valid @RequestBody CreateTenantRequest request
    ) {
        if (!adminApiKey.equals(providedKey)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Tenant tenant = tenantService.onboard(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TenantResponse.from(tenant));
    }
}
