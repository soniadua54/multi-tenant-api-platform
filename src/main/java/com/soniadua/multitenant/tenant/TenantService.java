package com.soniadua.multitenant.tenant;

import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public Tenant onboard(CreateTenantRequest request) {
        if (tenantRepository.existsBySlug(request.slug())) {
            throw new DuplicateTenantSlugException(request.slug());
        }
        int rpm = request.requestsPerMinute() == null ? 60 : request.requestsPerMinute();
        Tenant tenant = new Tenant(request.slug(), request.name(), rpm);
        return tenantRepository.save(tenant);
    }

    public Tenant getById(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new TenantNotFoundException(tenantId));
    }
}
