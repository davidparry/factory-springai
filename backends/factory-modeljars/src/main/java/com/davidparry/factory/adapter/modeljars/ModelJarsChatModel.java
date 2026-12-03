package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

import com.integrallis.models.api.SamplingOptions;
import com.integrallis.models.api.TextGenerationModel;
import com.integrallis.models.runtime.chat.ChatTemplate;
import com.integrallis.models.spring.ai.ModelsSpringAiChatModel;
import io.micrometer.observation.ObservationRegistry;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarRuntime;
import org.modeljars.ModelJars;
import org.modeljars.ModelLoadOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

import com.davidparry.factory.adapter.pass.StepFailedException;

/**
 * One Spring AI chat model for every model ModelJars runs, picked by the marker coordinate each
 * request names. A model opens on its first call with the window its {@code num-ctx} sets, which
 * sizes its KV cache, and stays open until shutdown; asked for another window, it opens again.
 * {@code think} picks the chat template with or without the thinking block, and a reply that thinks
 * first comes back with the block removed. A ModelJars failure is thrown as the
 * {@link StepFailedException} {@link ModelJarsFailures} makes of it. Calls on an open model take turns,
 * {@code factory.modeljars.calls-per-model} at a time and in the order they came; ModelJars itself
 * runs one call at a time on an open model, so steps running together queue whatever that setting is.
 */
public final class ModelJarsChatModel implements ChatModel, AutoCloseable {

    /** Opens the model a coordinate names with a window of so many tokens, downloading its weights on first use. */
    @FunctionalInterface
    interface Opener {

        Opened open(String coordinate, int window);
    }

    /** An open model: what generates its tokens, the template it was qualified with, its capabilities and what closes it. */
    record Opened(TextGenerationModel model, ChatTemplate template, Set<String> capabilities, AutoCloseable resources) {

        static Opened of(ModelJarRuntime runtime) {
            return new Opened(runtime.model(), runtime.chatTemplate(), runtime.descriptor().capabilities(), runtime);
        }
    }

    /** ModelJars itself, which checks the weights against the marker's SHA-256 before it loads them. */
    static final Opener MODELJARS = (coordinate, window) -> Opened.of(ModelJars.openRuntime(ModelJar.of(coordinate),
            ModelLoadOptions.builder().maxContextLength(window).build()));

    private static final Logger log = LoggerFactory.getLogger(ModelJarsChatModel.class);

    private static final String THINK_END = "</think>";

    private final Opener opener;

    private final ObservationRegistry observations;

    private final int callsPerModel;

    private final Map<Window, OpenModel> models = new ConcurrentHashMap<>();

    private volatile boolean closed;

    ModelJarsChatModel(Opener opener, ObservationRegistry observations, int callsPerModel) {
        this.opener = Objects.requireNonNull(opener, "opener");
        this.observations = Objects.requireNonNull(observations, "observations");
        this.callsPerModel = callsPerModel;
    }

    /** Options of this model's own family, so Spring AI's merge keeps a request's window, seed and think. */
    @Override
    public ChatOptions getOptions() {
        return ModelJarsChatOptions.builder().build();
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        if (!(prompt.getOptions() instanceof ModelJarsChatOptions options) || options.getModel() == null
                || options.getNumCtx() == null) {
            throw new IllegalArgumentException(
                    "modeljars needs ModelJarsChatOptions naming the model's marker coordinate and its window, num-ctx");
        }
        try {
            return this.models.computeIfAbsent(new Window(options.getModel(), options.getNumCtx()), OpenModel::new)
                .call(prompt, options);
        }
        catch (RuntimeException ex) {
            throw ModelJarsFailures.classify(ex)
                .<RuntimeException>map(failure -> new StepFailedException(failure, ex))
                .orElse(ex);
        }
    }

    /** Closes every open model no call is running on; one still answering is left to the JVM's exit. */
    @Override
    public void close() {
        this.closed = true;
        this.models.values().forEach(OpenModel::close);
    }

    private static SamplingOptions defaults(Integer seed) {
        SamplingOptions.Builder defaults = SamplingOptions.builder();
        if (seed != null) {
            defaults.seed(seed);
        }
        return defaults.build();
    }

    /** Each reply after its thinking block; one cut off inside the block is left whole, to fail as truncated. */
    private static ChatResponse withoutThinking(ChatResponse response) {
        List<Generation> answers = response.getResults().stream().map(ModelJarsChatModel::answer).toList();
        return new ChatResponse(answers, response.getMetadata());
    }

    private static Generation answer(Generation generation) {
        String text = generation.getOutput().getText();
        int end = text == null ? -1 : text.lastIndexOf(THINK_END);
        if (end < 0) {
            return generation;
        }
        String answer = text.substring(end + THINK_END.length()).stripLeading();
        return new Generation(generation.getOutput().mutate().content(answer).build(), generation.getMetadata());
    }

    private record Window(String coordinate, int tokens) {
    }

    private record Variant(ChatTemplate template, Integer seed) {
    }

    /** One model opened with one window; a failed open is tried again on the next call. */
    private final class OpenModel {

        private final Window window;

        private final Semaphore turns;

        private final Map<Variant, ModelsSpringAiChatModel> adapters = new ConcurrentHashMap<>();

        private Opened opened;

        OpenModel(Window window) {
            this.window = window;
            this.turns = new Semaphore(ModelJarsChatModel.this.callsPerModel, true);
        }

        ChatResponse call(Prompt prompt, ModelJarsChatOptions options) {
            awaitTurn();
            try {
                Opened model = open();
                ChatTemplate template = ChatTemplates.forThink(model.template(), options.getThink())
                    .orElseThrow(() -> new IllegalStateException(
                            "think is %s, but '%s' was qualified with chat template %s, which has no forms with and without its thinking block to switch between; leave think unset"
                                .formatted(options.getThink(), this.window.coordinate(), model.template().id())));
                ModelsSpringAiChatModel adapter = this.adapters.computeIfAbsent(
                        new Variant(template, options.getSeed()),
                        variant -> new ModelsSpringAiChatModel(model.model(), this.window.coordinate(),
                                variant.template(), defaults(variant.seed()), ModelJarsChatModel.this.observations,
                                model.capabilities()));
                ChatResponse response = adapter.call(prompt);
                return ChatTemplates.mayThink(template) ? withoutThinking(response) : response;
            }
            finally {
                this.turns.release();
            }
        }

        void close() {
            if (!this.turns.tryAcquire(ModelJarsChatModel.this.callsPerModel)) {
                log.warn("Left {} open: a call was still running on it at shutdown", this.window.coordinate());
                return;
            }
            try {
                synchronized (this) {
                    if (this.opened != null) {
                        closeQuietly(this.opened);
                        this.opened = null;
                        this.adapters.clear();
                    }
                }
            }
            finally {
                this.turns.release(ModelJarsChatModel.this.callsPerModel);
            }
        }

        private void awaitTurn() {
            try {
                this.turns.acquire();
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for a turn on " + this.window.coordinate(),
                        ex);
            }
        }

        private synchronized Opened open() {
            if (ModelJarsChatModel.this.closed) {
                throw new IllegalStateException(
                        "modeljars has shut down, so " + this.window.coordinate() + " cannot be opened");
            }
            if (this.opened == null) {
                long started = System.nanoTime();
                this.opened = ModelJarsChatModel.this.opener.open(this.window.coordinate(), this.window.tokens());
                log.info("Opened {} with a {}-token window in {} s", this.window.coordinate(), this.window.tokens(),
                        (System.nanoTime() - started) / 1_000_000_000);
            }
            return this.opened;
        }

        private void closeQuietly(Opened model) {
            try {
                model.resources().close();
            }
            catch (Exception ex) {
                log.warn("Closing {} failed with {}", this.window.coordinate(), ex.getClass().getSimpleName());
            }
        }
    }
}
