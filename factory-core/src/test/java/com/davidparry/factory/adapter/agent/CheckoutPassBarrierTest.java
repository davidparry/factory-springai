package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CheckoutPassBarrierTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    @Test
    void theSameThreadCanNestACheckoutLockForTheSameWork(@TempDir Path sandbox) {
        List<String> order = new ArrayList<>();

        String result = CheckoutPassBarrier.within(sandbox, WORK, () -> {
            order.add("outer entered");
            String nested = CheckoutPassBarrier.within(sandbox, WORK, () -> {
                order.add("inner ran");
                return "inner result";
            });
            order.add("outer resumed");
            return nested;
        });

        assertThat(result).isEqualTo("inner result");
        assertThat(CheckoutPassBarrier.within(sandbox, WORK, () -> order.add("next holder ran"))).isTrue();
        assertThat(order).containsExactly("outer entered", "inner ran", "outer resumed", "next holder ran");
    }

    @Test
    void anInterruptedCheckoutContenderSkipsItsActionAndKeepsItsInterrupt(@TempDir Path sandbox) {
        FutureTask<Void> contender = new FutureTask<>(() -> {
            assertThatIllegalStateException().isThrownBy(
                    () -> CheckoutPassBarrier.within(sandbox, WORK, CheckoutPassBarrierTest::unexpectedAction))
                    .withMessage("Interrupted waiting for the checkout of REQ-1")
                    .withCauseInstanceOf(InterruptedException.class);
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
            return null;
        });

        String holder = CheckoutPassBarrier.within(sandbox, WORK, () -> {
            Thread waiting = Thread.ofPlatform().daemon().start(contender);
            waiting.interrupt();
            assertThatCode(() -> contender.get(10, TimeUnit.SECONDS)).doesNotThrowAnyException();
            return "holder finished";
        });

        assertThat(holder).isEqualTo("holder finished");
        assertThat(CheckoutPassBarrier.within(sandbox, WORK, () -> "next holder")).isEqualTo("next holder");
    }

    @Test
    void anUnopenableLockFileSkipsTheActionAndCanBeRetried(@TempDir Path sandbox) throws IOException {
        Path lockFile = sandbox.resolve(".factory-pass-locks").resolve(TextDigest.sha256(WORK.value()) + ".lock");
        Files.createDirectories(lockFile);

        assertThatIllegalStateException()
                .isThrownBy(() -> CheckoutPassBarrier.within(sandbox, WORK, CheckoutPassBarrierTest::unexpectedAction))
                .withMessage("Could not lock the checkout of REQ-1")
                .withCauseInstanceOf(IOException.class);
        assertThat(lockFile).isDirectory();

        Files.delete(lockFile);
        assertThat(CheckoutPassBarrier.within(sandbox, WORK, () -> "recovered")).isEqualTo("recovered");
        assertThat(Files.isRegularFile(lockFile)).isTrue();
    }

    private static String unexpectedAction() {
        throw new AssertionError("A checkout action must not run without the lock");
    }
}
