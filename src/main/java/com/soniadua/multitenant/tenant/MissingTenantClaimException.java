package com.soniadua.multitenant.tenant;

public class MissingTenantClaimException extends RuntimeException {
    public MissingTenantClaimException() {
        super("JWT is missing a valid tenant_id claim");
    }
}
