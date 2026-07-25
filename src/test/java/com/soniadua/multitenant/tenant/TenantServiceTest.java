package com.soniadua.multitenant.tenant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock
    private TenantRepository tenantRepository;

    @InjectMocks
    private TenantService tenantService;

    @Test
    void onboard_createsNewTenant_whenSlugIsUnique() {
        CreateTenantRequest request = new CreateTenantRequest("Acme Inc", "acme", 100);
        when(tenantRepository.existsBySlug("acme")).thenReturn(false);
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(inv -> inv.getArgument(0));

        Tenant created = tenantService.onboard(request);

        assertThat(created.getSlug()).isEqualTo("acme");
        assertThat(created.getName()).isEqualTo("Acme Inc");
        assertThat(created.getRequestsPerMinute()).isEqualTo(100);
        verify(tenantRepository).save(any(Tenant.class));
    }

    @Test
    void onboard_defaultsRequestsPerMinuteTo60_whenNotProvided() {
        CreateTenantRequest request = new CreateTenantRequest("Acme Inc", "acme", null);
        when(tenantRepository.existsBySlug("acme")).thenReturn(false);
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(inv -> inv.getArgument(0));

        Tenant created = tenantService.onboard(request);

        assertThat(created.getRequestsPerMinute()).isEqualTo(60);
    }

    @Test
    void onboard_throws_whenSlugAlreadyExists() {
        CreateTenantRequest request = new CreateTenantRequest("Acme Inc", "acme", 60);
        when(tenantRepository.existsBySlug("acme")).thenReturn(true);

        assertThatThrownBy(() -> tenantService.onboard(request))
                .isInstanceOf(DuplicateTenantSlugException.class);

        verify(tenantRepository, never()).save(any());
    }

    @Test
    void getById_throws_whenTenantDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(tenantRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tenantService.getById(id))
                .isInstanceOf(TenantNotFoundException.class);
    }
}
