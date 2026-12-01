package com.davidparry.factory.adapter.modeljars;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.modeljars.ModelJarDescriptor;
import org.modeljars.ModelJarException;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;

import com.davidparry.factory.adapter.llm.FinishReasons;
import com.davidparry.factory.adapter.llm.ModelLimitsSource;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.model.ModelProfile;

/**
 * Models run inside this JVM by ModelJars, each named by the Maven coordinate of its marker JAR:
 * {@code num-ctx} sizes the window and KV cache a model opens with, {@code seed} starts its sampler
 * and {@code think} picks the chat template with or without the thinking block. A marker pins its
 * weights by SHA-256, so the profile's digest has to be the marker's. The weights download from
 * Hugging Face into {@code ~/.modeljars/cache} on a model's first call, and inference runs on the
 * CPU through the JDK's Vector API and native kernels, so the JVM needs both {@link #JVM_FLAGS}.
 * A prompt that overflows the window fails rather than losing its start. An open model keeps what it
 * read of the prompt before, so a prompt that starts the same way is read only from where the two differ.
 */
public final class ModelJarsSupport implements ProviderSupport, AutoCloseable {

    /** How a profile pins a marker's weights: this prefix and the SHA-256 the marker records. */
    static final String DIGEST = "sha256:";

    /** How ModelJars begins its error for a name no marker on the classpath has. */
    static final String NOT_FOUND = "No ModelJar matched ";

    /** The flags inference needs, on the java command line or in {@code JDK_JAVA_OPTIONS}. */
    static final List<String> JVM_FLAGS = List.of("--add-modules=jdk.incubator.vector",
            "--enable-native-access=ALL-UNNAMED");

    private static final List<String> NOT_FOUND_MESSAGES = List.of(NOT_FOUND, "No qualified ModelJar matched ");

    private static final List<String> UNREACHABLE_MESSAGES = List.of("Unable to download ",
            "Unable to install model artifact ", "Unable to verify model artifact: ");

    /** What the models libraries say when a prompt runs past the window the model was opened with. */
    private static final Pattern OVERFLOW = Pattern
        .compile("position out of range|exceeds?\\b.*\\bcontext|reached context length");

    private static final String MODELS_LIBRARIES = "com.integrallis.models.";

    private static final FinishReasons FINISH_REASONS = FinishReasons.normal("STOP").truncated("LENGTH");

    private final ModelJarsChatModel model;

    private final ModelJarsCatalog catalog;

    private final Supplier<List<String>> missingJvmFlags;

    /** {@code missingJvmFlags} names the {@link #JVM_FLAGS} this JVM started without. */
    ModelJarsSupport(ModelJarsChatModel model, ModelJarsCatalog catalog, Supplier<List<String>> missingJvmFlags) {
        this.model = Objects.requireNonNull(model, "model");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.missingJvmFlags = Objects.requireNonNull(missingJvmFlags, "missingJvmFlags");
    }

    /** The {@link #JVM_FLAGS} this JVM started without. */
    static List<String> missingJvmFlags() {
        List<String> missing = new ArrayList<>();
        if (ModuleLayer.boot().findModule("jdk.incubator.vector").isEmpty()) {
            missing.add(JVM_FLAGS.get(0));
        }
        if (!ModelJarsSupport.class.getModule().isNativeAccessEnabled()) {
            missing.add(JVM_FLAGS.get(1));
        }
        return missing;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.MODELJARS;
    }

    @Override
    public Optional<ChatModel> chatModel() {
        return Optional.of(this.model);
    }

    @Override
    public ChatOptions.Builder<?> options(ResolvedModel resolved) {
        return ModelJarsChatOptions.builder()
            .model(resolved.model())
            .maxTokens(resolved.maxTokens())
            .numCtx(resolved.numCtx())
            .seed(resolved.seed())
            .think(resolved.think());
    }

    @Override
    public Set<String> keys() {
        return Set.of("top-k", "seed", "think", "num-ctx");
    }

    /**
     * A model is named by its marker's full coordinate, never an alias or another version, and its
     * profile pins the marker's weights. The window has to be set, because it sizes the KV cache the
     * model opens with. Setting {@code think} is refused unless each template the model was qualified
     * with can switch, and every model is refused in a JVM started without {@link #JVM_FLAGS}.
     */
    @Override
    public void requireServable(ModelSettings.Merged merged, ModelProfile profile) {
        String model = profile.model();
        String key = merged.keyOf("model");
        ModelJarDescriptor marker = this.catalog.marker(model)
            .orElseThrow(() -> new IllegalStateException(
                    "%s is '%s', which names no ModelJars marker on the classpath; name a packaged marker by its full Maven coordinate, group:artifact:version"
                        .formatted(key, model)));
        String digest = marker.sha256().map(DIGEST::concat).orElse(null);
        if (!Objects.equals(profile.digest(), digest)) {
            throw new IllegalStateException(
                    "%s is '%s', whose profile pins %s but whose marker pins %s; set the profile's digest to the marker's, in models/profiles.yml or factory.models.profiles.[%s]"
                        .formatted(key, model, profile.digest() == null ? "no build" : profile.digest(), digest,
                                model));
        }
        if (profile.numCtx() == null) {
            throw new IllegalStateException(
                    "%s is '%s', whose profile sets no num-ctx; set the window modeljars opens it with, which sizes its KV cache, in models/profiles.yml or factory.models.profiles.[%s]"
                        .formatted(key, model, model));
        }
        Boolean think = merged.settings().think();
        if (think != null && !this.catalog.switchesThinking(marker)) {
            throw new IllegalStateException(
                    "%s is %s, but '%s' has no chat template both with and without its thinking block; leave it unset"
                        .formatted(merged.keyOf("think"), think, model));
        }
        List<String> missing = this.missingJvmFlags.get();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "%s is '%s', which modeljars runs inside this JVM, but the JVM started without %s; start java with %s, or set JDK_JAVA_OPTIONS to them"
                        .formatted(key, model, String.join(" and ", missing), String.join(" ", JVM_FLAGS)));
        }
    }

    /**
     * A name no marker on the classpath matches is {@code not-found}, and weights that could not be
     * downloaded, installed or read are {@code provider-unreachable}, worth another try; any other ModelJars
     * error, a SHA-256 mismatch included, is {@code provider-unavailable}. An argument error the models
     * libraries throw for a prompt past the window is {@code context-budget}.
     */
    @Override
    public Optional<StepFailure> classify(Throwable error) {
        if (error instanceof ModelJarException failure) {
            return Optional.of(fromModelJars(failure.getMessage()));
        }
        if (error instanceof IllegalArgumentException argument && overflowed(argument)) {
            return Optional.of(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                    "the prompt does not fit the window the model was opened with"));
        }
        return Optional.empty();
    }

    @Override
    public Optional<ModelLimitsSource> limitsSource() {
        return Optional.of(new ModelJarsLimitsSource(this.catalog));
    }

    @Override
    public FinishReasons finishReasons() {
        return FINISH_REASONS;
    }

    /** Closes the models that are open, at shutdown. */
    @Override
    public void close() {
        this.model.close();
    }

    private static StepFailure fromModelJars(String message) {
        String text = message == null ? "" : message;
        if (NOT_FOUND_MESSAGES.stream().anyMatch(text::startsWith)) {
            return new StepFailure.Fatal(ReasonCode.NOT_FOUND, "no ModelJars marker on the classpath names the model");
        }
        if (UNREACHABLE_MESSAGES.stream().anyMatch(text::startsWith)) {
            return new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE,
                    "the model's weights could not be downloaded or verified");
        }
        return new StepFailure.Fatal(ReasonCode.PROVIDER_UNAVAILABLE, "ModelJars cannot run the model in this JVM");
    }

    /** Only an argument error the models libraries throw themselves, so another library's message never matches. */
    private static boolean overflowed(IllegalArgumentException error) {
        StackTraceElement[] trace = error.getStackTrace();
        return error.getMessage() != null && trace.length > 0 && trace[0].getClassName().startsWith(MODELS_LIBRARIES)
                && OVERFLOW.matcher(error.getMessage()).find();
    }
}
