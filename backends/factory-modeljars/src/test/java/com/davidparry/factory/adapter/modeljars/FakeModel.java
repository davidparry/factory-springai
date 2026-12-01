package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.integrallis.models.api.BackendDiagnostics;
import com.integrallis.models.api.GenerationUsage;
import com.integrallis.models.api.SamplingOptions;
import com.integrallis.models.api.StopReason;
import com.integrallis.models.api.TextGenerationModel;
import com.integrallis.models.api.TokenStream;

/** Weights that answer from a script and record each rendered prompt and its sampling, in place of a real model. */
final class FakeModel implements TextGenerationModel {

    final List<String> prompts = new CopyOnWriteArrayList<>();

    final List<SamplingOptions> sampling = new CopyOnWriteArrayList<>();

    /** Calls inside {@link #generate} now, and the most there have been at once. */
    final AtomicInteger running = new AtomicInteger();

    final AtomicInteger mostAtOnce = new AtomicInteger();

    private volatile String reply = "{\"ready\":true}";

    private volatile StopReason stop = StopReason.EOS;

    private volatile CountDownLatch hold = new CountDownLatch(0);

    FakeModel replying(String reply, StopReason stop) {
        this.reply = reply;
        this.stop = stop;
        return this;
    }

    /** Keeps every call inside the model until {@code release} counts down. */
    FakeModel holdingUntil(CountDownLatch release) {
        this.hold = release;
        return this;
    }

    @Override
    public String modelName() {
        return "fake";
    }

    @Override
    public BackendDiagnostics diagnostics() {
        return BackendDiagnostics.unavailable("fake");
    }

    @Override
    public void generate(String prompt, SamplingOptions options, TokenStream stream) {
        this.prompts.add(prompt);
        this.sampling.add(options);
        this.mostAtOnce.accumulateAndGet(this.running.incrementAndGet(), Math::max);
        try {
            if (!this.hold.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("the test never released the model");
            }
            stream.onToken(this.reply);
            stream.onComplete(new GenerationUsage(prompt.length() / 4, this.reply.length() / 4), this.stop);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            stream.onError(ex);
        }
        finally {
            this.running.decrementAndGet();
        }
    }
}
