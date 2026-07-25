# multi-tenant-api-platform

A multi-tenant REST API scaffold — tenant isolation, JWT auth (Auth0-ready), per-tenant rate limiting, and request tracing. Built as a portfolio project to demonstrate real multi-tenant backend patterns, not another CRUD demo.

## What's actually in here

- **Tenant onboarding** — an admin-gated endpoint that provisions a new tenant with its own per-minute rate-limit budget.
- **One tenant-scoped resource (Tickets)** — every read/write is isolated by `tenant_id` at the query layer, not just at the API layer.
- **JWT authentication**, Auth0-ready via `issuer-uri`, with a local HS256 substitute so the whole thing runs without a cloud account.
- **Per-tenant rate limiting** — a Redis-backed fixed-window counter, not a black-box library, so the tradeoffs are visible and explainable.
- **Request tracing** — every request gets a trace ID (incoming `X-Trace-Id` header or a generated one), propagated through logs via MDC and returned in the response header.
- **Structured JSON logging** in non-local environments (`logstash-logback-encoder`), human-readable console logs locally.

## Quickstart (no Auth0 account needed)

```bash
docker compose up --build
```

This starts Postgres, Redis, and the app with `SPRING_PROFILES_ACTIVE=local`, which swaps Auth0 out for a local HS256 JWT decoder (see `LocalJwtConfig`). The app comes up on `http://localhost:8080`.

### Onboard a tenant

```bash
curl -X POST http://localhost:8080/api/admin/tenants \
  -H "Content-Type: application/json" \
  -H "X-Admin-Api-Key: local-dev-admin-key" \
  -d '{"name": "Acme Inc", "slug": "acme", "requestsPerMinute": 30}'
```

Note the returned `id` — that's the UUID that needs to end up as the `tenant_id` claim in that tenant's JWTs.

### Mint a local test JWT (no Auth0 needed)

The local profile validates tokens signed with the shared secret in `docker-compose.yml` (`LOCAL_JWT_SECRET`). Mint one with a short Python script:

```bash
pip install pyjwt --break-system-packages
python3 - <<'EOF'
import jwt, time

secret = "this-is-a-local-only-dev-secret-not-for-real-use-32b"
token = jwt.encode(
    {
        "sub": "test-user",
        "tenant_id": "PASTE_THE_TENANT_ID_FROM_ONBOARDING_HERE",
        "iat": int(time.time()),
        "exp": int(time.time()) + 3600,
    },
    secret,
    algorithm="HS256",
)
print(token)
EOF
```

### Call the tenant-scoped API

```bash
TOKEN="paste the token here"

curl -X POST http://localhost:8080/api/tickets \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title": "Login broken", "description": "Users cannot sign in"}'

curl http://localhost:8080/api/tickets \
  -H "Authorization: Bearer $TOKEN"
```

Every response includes an `X-Trace-Id` header — grep the app logs for that value to see everything that happened for that specific request.

## Switching to real Auth0

1. Create an Auth0 tenant and API (Applications → APIs).
2. Set `AUTH0_ISSUER_URI` to your tenant's issuer, e.g. `https://YOUR_TENANT.us.auth0.com/`, and unset `SPRING_PROFILES_ACTIVE=local`.
3. The `tenant_id` claim needs to land in the JWT somehow — Auth0 doesn't know about your tenant model natively. The real-world way to do this is an [Auth0 Action](https://auth0.com/docs/customize/actions) on the login flow that looks up the authenticated user's tenant and adds `tenant_id` as a custom claim before the token is issued. That lookup (and the tenant-provisioning API call to configure it per-tenant) is deliberately out of scope for this scaffold — it's an integration project of its own, and the point here is the API platform's isolation/auth/rate-limit/tracing patterns, not building an Auth0 Action.

