CREATE TABLE tenants (
    id                  UUID PRIMARY KEY,
    slug                VARCHAR(40) NOT NULL UNIQUE,
    name                VARCHAR(255) NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    requests_per_minute INTEGER NOT NULL DEFAULT 60,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE tickets (
    id           UUID PRIMARY KEY,
    tenant_id    UUID NOT NULL REFERENCES tenants (id),
    title        VARCHAR(255) NOT NULL,
    description  TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Every ticket query filters by tenant_id (see TicketRepository) — this
-- index is what keeps that filter cheap as the table grows, instead of a
-- full scan per request once there's more than a handful of tenants.
CREATE INDEX idx_tickets_tenant_id ON tickets (tenant_id);
