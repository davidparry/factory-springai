package com.davidparry.factory.adapter.redis;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RedisSpendStoreTest {

    @Test
    void spendRedisCannotRangeOverIsNone() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ZSetOperations<String, String> sorted = mock(ZSetOperations.class);
        doReturn(sorted).when(redis).opsForZSet();
        when(sorted.rangeByScore(anyString(), anyDouble(), anyDouble())).thenReturn(null);

        assertThat(new RedisSpendStore(redis, "factory").since("budget", Instant.EPOCH)).isEmpty();
    }
}
