package com.soniadua.multitenant.ratelimit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimiterServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void allow_returnsTrue_whenUnderLimit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(5L);

        RateLimiterService service = new RateLimiterService(redisTemplate);
        boolean allowed = service.allow(UUID.randomUUID(), 60);

        assertThat(allowed).isTrue();
    }

    @Test
    void allow_returnsFalse_whenOverLimit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(61L);

        RateLimiterService service = new RateLimiterService(redisTemplate);
        boolean allowed = service.allow(UUID.randomUUID(), 60);

        assertThat(allowed).isFalse();
    }

    @Test
    void allow_setsExpiry_onlyOnFirstRequestInWindow() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        RateLimiterService service = new RateLimiterService(redisTemplate);
        service.allow(UUID.randomUUID(), 60);

        verify(redisTemplate).expire(anyString(), eq(Duration.ofSeconds(90)));
    }

    @Test
    void allow_doesNotResetExpiry_onSubsequentRequestsInSameWindow() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(2L);

        RateLimiterService service = new RateLimiterService(redisTemplate);
        service.allow(UUID.randomUUID(), 60);

        verify(redisTemplate, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    void allow_failsOpen_whenRedisIsUnreachable() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        // increment() returning null models a Redis connection failure —
        // the underlying client throws/short-circuits in real failure
        // modes, but the null-check in RateLimiterService is what fails
        // open rather than blocking every request platform-wide because
        // Redis had a bad moment.
        when(valueOperations.increment(anyString())).thenReturn(null);

        RateLimiterService service = new RateLimiterService(redisTemplate);
        boolean allowed = service.allow(UUID.randomUUID(), 60);

        assertThat(allowed).isTrue();
    }
}
