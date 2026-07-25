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

## Design decisions worth knowing (interview-relevant)

- **Tenant isolation is enforced at the query layer, not via a JPA relationship.** `Ticket.tenantId` is a plain column, and every `TicketRepository` method takes `tenantId` explicitly (see `findByIdAndTenantId`). A `@ManyToOne` association would be easy for a future change to accidentally bypass with a raw `findAll()`; requiring `tenantId` as an explicit parameter on every query makes the isolation boundary something the compiler enforces, not something a reviewer has to remember to check for.
- **Rate limiting is a fixed window, not a sliding window or token bucket — and that's a real tradeoff, not an oversight.** A tenant can burst up to ~2x their budget by concentrating requests across a window boundary. A sliding-window log or token bucket removes that at the cost of more state per key. Worth being able to name which one you picked and why in an interview, not just that "rate limiting is handled."
- **Tenant onboarding bypasses the JWT flow on purpose.** A brand-new tenant doesn't have a token yet — nothing has issued one for them. Real platforms gate onboarding behind an internal admin service or the identity provider's management API; this scaffold uses a static admin API key as the stand-in.
- **The rate limiter fails open, not closed.** If Redis is unreachable, requests are allowed rather than rejected — a broken rate limiter shouldn't take the whole API down. A production version would also alert on this.
- **Trace ID is a servlet-level filter, not part of the Spring Security chain**, so a request that fails authentication still gets a trace ID in its logs and its error response — exactly the request you'll want to correlate when someone's token isn't working.

## Testing

```bash
mvn test
```

Unit tests cover tenant onboarding (including the duplicate-slug and not-found paths), ticket tenant-isolation (proving a ticket ID from tenant A can't be read via tenant B's context), and the rate limiter's fixed-window behavior (including the fail-open path when Redis is unreachable). These are pure unit tests against mocked repositories/Redis — no embedded database or Testcontainers required to run them.

## Deliberately out of scope for v1

Multi-region, real email/SMS-style side effects, the Auth0 Action that provisions `tenant_id` claims, and admin UI. Add these later as v2 commits if you want more visible history — don't block getting this live on any of them.
