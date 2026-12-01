package com.davidparry.factory.adapter.redis;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;

@ExtendWith(OutputCaptureExtension.class)
class RedisContextLocksTest {

    @Test
    void anInterruptedWaitRunsNothingAndKeepsTheInterrupt() {
        RedisContextLocks locks = new RedisContextLocks(mock(RedisConnectionFactory.class), "factory",
                Duration.ofSeconds(30));
        AtomicBoolean ran = new AtomicBoolean();
        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException()
                    .isThrownBy(() -> locks.withLock(new ContextId("product:billing"), () -> ran.set(true)))
                    .withMessage("Interrupted waiting for the lock on context product:billing");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
            assertThat(ran).isFalse();
        }
        finally {
            Thread.interrupted();
            locks.close();
        }
    }

    @Test
    void aRenewalInterruptedByTheReleaseIsNotAFailure(CapturedOutput output) {
        RedisSystemException interrupted = new RedisSystemException("Redis command interrupted",
                new IllegalStateException(new InterruptedException()));

        assertThat(RedisContextLocks.renewalFailed(interrupted)).isFalse();
        assertThat(output).doesNotContain("could not be renewed");
    }

    @Test
    void anyOtherRenewalFailureIsReported(CapturedOutput output) {
        assertThat(RedisContextLocks.renewalFailed(new RedisConnectionFailureException("Redis is down"))).isTrue();
        assertThat(output).contains("A context lock lease could not be renewed");
    }
}
