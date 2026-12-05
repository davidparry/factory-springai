package com.davidparry.factory.adapter.redis;

import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class RedisPersistenceCheckTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    private final RedisPersistenceCheck check = new RedisPersistenceCheck(this.redis);

    @Test
    void aRedisWithoutAppendOnlyPersistenceIsReported(CapturedOutput output) {
        answer("0");

        assertThat(this.check.check()).isTrue();
        assertThat(output).contains("Redis reports append-only persistence off");
    }

    @Test
    void aRedisThatKeepsItsDataIsNotReported(CapturedOutput output) {
        answer("1");

        assertThat(this.check.check()).isFalse();
        assertThat(output).doesNotContain("persistence off");
    }

    @Test
    @SuppressWarnings("unchecked")
    void aReadyApplicationIsCheckedOffTheStartupThread() throws Exception {
        CompletableFuture<Thread> checking = new CompletableFuture<>();
        Properties info = new Properties();
        info.setProperty("aof_enabled", "1");
        when(this.redis.execute(any(RedisCallback.class))).thenAnswer(invocation -> {
            checking.complete(Thread.currentThread());
            return info;
        });

        this.check.onApplicationEvent(mock(ApplicationReadyEvent.class));

        Thread thread = checking.get(10, TimeUnit.SECONDS);
        assertThat(thread.isVirtual()).isTrue();
        assertThat(thread.getName()).isEqualTo("factory-redis-persistence-check");
    }

    @Test
    void aRedisThatWillNotSayIsLeftAlone(CapturedOutput output) {
        when(this.redis.execute(any(RedisCallback.class))).thenThrow(new RedisConnectionFailureException("INFO is off"));

        assertThat(this.check.check()).isFalse();
        assertThat(output).doesNotContain("persistence off");
    }

    @SuppressWarnings("unchecked")
    private void answer(String aofEnabled) {
        Properties info = new Properties();
        info.setProperty("aof_enabled", aofEnabled);
        when(this.redis.execute(any(RedisCallback.class))).thenReturn(info);
    }
}
