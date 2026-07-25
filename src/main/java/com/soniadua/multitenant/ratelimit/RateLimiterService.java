package com.soniadua.multitenant.ratelimit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Fixed-window counter using Redis INCR + EXPIRE, keyed per tenant per
 * calendar minute. Deliberately not a sliding-window/token-bucket
 * implementation — fixed window is a few lines of INCR/EXPIRE with no
 * extra library, at the cost of a known, explainable tradeoff: a tenant
 * can burst up to ~2x their per-minute limit if they concentrate requests
 * across a window boundary (e.g. the last second of minute N and the
 * first second of minute N+1). That tradeoff is the actual interview
 * talking point — a sliding-window log or token bucket removes it at the
 * cost of more state per key. Worth knowing which one you chose and why,
 * not just that a library did it for you.
 */
@Service
public class RateLimiterService {

    private static final String KEY_PREFIX = "ratelimit:";

    private final StringRedisTemplate redisTemplate;

    public RateLimiterService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * @return true if the request is allowed, false if the tenant is over
     *         budget for the current window.
     */
    public boolean allow(UUID tenantId, int requestsPerMinute) {
        long epochMinute = Instant.now().getEpochSecond() / 60;
        String key = KEY_PREFIX + tenantId + ":" + epochMinute;

        Long count = redisTemplate.opsForValue().increment(key);
        if (count == null) {
            // Redis unreachable or misbehaving — fail open rather than
            // taking the whole API down because rate limiting broke. A
            // production system would also emit a metric/alert here.
            return true;
        }
        if (count == 1L) {
            // Only the request that created this window sets the expiry —
            // every subsequent INCR on the same key must NOT reset the TTL,
            // or a steady stream of requests would keep the key alive
            // forever and the window would never roll over.
            redisTemplate.expire(key, Duration.ofSeconds(90));
        }
        return count <= requestsPerMinute;
    }
}
