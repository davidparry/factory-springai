package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.Thinking;

/**
 * Checks each model's profile against what its provider reports, on the model's first call and
 * from the health endpoint, never during startup: the application has to start whether or not
 * Ollama is running. Every model in any agent's list is checked, fallbacks included.
 *
 * <p>A profile that claims a larger window or output limit than the provider serves disables the
 * model, because every budget computed from it would be wrong. So does a name the provider resolves
 * to another id, an alias, and a build other than the one the profile pins: what would answer is
 * not the model that was profiled and tested. Smaller differences and missing
 * capabilities are logged and counted but leave the model running. A provider that cannot be
 * reached leaves the model unverified, and one without the model reports it missing; both are
 * asked again after {@code recheckAfter}.
 */
public class ModelLimitsVerifier implements ModelGate {

    private static final Logger log = LoggerFactory.getLogger(ModelLimitsVerifier.class);

    /** What one check of a model found. */
    public enum Status {

        /** The provider agrees with the profile. */
        VERIFIED,

        /** They differ in a way the budget survives; logged and counted. */
        MISMATCH,

        /**
         * The profile claims more than the model has, the name is an alias, or the build is not
         * the one the profile pins; calls on the model are refused.
         */
        DISABLED,

        /** The provider could not be asked; the profile is trusted until the next check. */
        UNVERIFIED,

        /** The provider has no model by that name, so its calls fail until it is pulled or renamed. */
        MISSING,

        /** The provider publishes no limits, so the profile is all there is. */
        PROFILE_ONLY,

        /** Verification is switched off. */
        SKIPPED
    }

    /**
     * The check of {@code model}, resolved for {@code role}: its {@code status} and the
     * {@code detail} behind it.
     */
    public record RoleLimits(ModelRole role, String model, Status status, String detail) {
    }

    private record Checked(RoleLimits limits, Instant at) {
    }

    private final GuardedChatClientFactory models;

    private final Providers providers;

    private final Map<ModelProvider, ModelLimitsSource> sources;

    private final boolean enabled;

    private final Clock clock;

    private final Duration recheckAfter;

    private final ModelLimitsListener listener;

    private final FailureClassifier classifier;

    private final ConcurrentMap<String, CompletableFuture<Checked>> checked = new ConcurrentHashMap<>();

    /**
     * Each provider's own {@link ProviderSupport#limitsSource() source} is asked unless one of
     * {@code declared} answers for that provider; of two declared for one provider, the later is asked.
     */
    public ModelLimitsVerifier(GuardedChatClientFactory models, Providers providers, List<ModelLimitsSource> declared,
            boolean enabled, Clock clock, Duration recheckAfter, ModelLimitsListener listener,
            FailureClassifier classifier) {
        this.models = Objects.requireNonNull(models, "models");
        this.providers = Objects.requireNonNull(providers, "providers");
        Map<ModelProvider, ModelLimitsSource> byProvider = new EnumMap<>(ModelProvider.class);
        providers.all().forEach(support -> support.limitsSource()
                .ifPresent(source -> byProvider.put(source.provider(), source)));
        declared.forEach(source -> byProvider.put(source.provider(), source));
        this.sources = byProvider;
        this.enabled = enabled;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.recheckAfter = Objects.requireNonNull(recheckAfter, "recheckAfter");
        this.listener = Objects.requireNonNull(listener, "listener");
        this.classifier = Objects.requireNonNull(classifier, "classifier");
    }

    /** Refuses the call when the model is disabled; otherwise returns at once after the first check. */
    @Override
    public void requireUsable(ResolvedModel model) {
        RoleLimits limits = check(model);
        if (limits.status() == Status.DISABLED) {
            throw new ModelLimitsException(model.role(), limits.model(), limits.detail());
        }
    }

    /** {@link #requireUsable(ResolvedModel)} for the category's default model. */
    public void requireUsable(ModelRole role) {
        requireUsable(this.models.resolve(role));
    }

    /** The check of the category's default model. */
    public RoleLimits check(ModelRole role) {
        return check(this.models.resolve(role));
    }

    /** The checks of every model any agent may run on: category defaults, agent overrides and fallbacks. */
    public List<RoleLimits> checkAll() {
        for (ModelRole role : ModelRole.values()) {
            this.models.resolve(role);
        }
        return this.models.resolvedModels().stream().map(this::check).toList();
    }

    /**
     * The check of {@code model}, asked of its provider on the first call; an unverified or missing
     * model is asked again once {@code recheckAfter} has passed. Callers on one model share a
     * single question to its provider; callers on other models never wait for it.
     */
    public RoleLimits check(ResolvedModel model) {
        if (!this.enabled) {
            return new RoleLimits(model.role(), model.model(), Status.SKIPPED, "verification is off");
        }
        String key = checkKey(model);
        while (true) {
            CompletableFuture<Checked> current = this.checked.get(key);
            if (current == null) {
                CompletableFuture<Checked> mine = new CompletableFuture<>();
                if (this.checked.putIfAbsent(key, mine) == null) {
                    return ask(key, model, mine);
                }
                continue;
            }
            Checked previous;
            try {
                previous = current.join();
            }
            catch (CompletionException ex) {
                continue;
            }
            if (!askAgain(previous.limits().status())
                    || this.clock.instant().isBefore(previous.at().plus(this.recheckAfter))) {
                return previous.limits();
            }
            CompletableFuture<Checked> mine = new CompletableFuture<>();
            if (this.checked.replace(key, current, mine)) {
                return ask(key, model, mine);
            }
        }
    }

    /** A failed question is forgotten before its waiters wake, so the next of them asks again. */
    private RoleLimits ask(String key, ResolvedModel model, CompletableFuture<Checked> pending) {
        Instant now = this.clock.instant();
        RoleLimits fresh;
        try {
            fresh = discover(model.role(), model);
        }
        catch (RuntimeException | Error ex) {
            this.checked.remove(key, pending);
            pending.completeExceptionally(ex);
            throw ex;
        }
        pending.complete(new Checked(fresh, now));
        report(fresh);
        return fresh;
    }

    private static boolean askAgain(Status status) {
        return status == Status.UNVERIFIED || status == Status.MISSING;
    }

    /** Everything {@link #compare} reads, so two agents that pin different windows are checked apart. */
    private static String checkKey(ResolvedModel model) {
        ModelProfile profile = model.profile();
        return String.join("|", model.key(), String.valueOf(profile.window()), String.valueOf(profile.contextWindow()),
                String.valueOf(profile.maxOutputTokens()), String.valueOf(model.effort()),
                String.valueOf(profile.digest()));
    }

    private RoleLimits discover(ModelRole role, ResolvedModel model) {
        ModelLimitsSource source = this.sources.get(model.provider());
        if (source == null) {
            return new RoleLimits(role, model.model(), Status.PROFILE_ONLY, "the provider publishes no limits");
        }
        DiscoveredLimits found;
        try {
            found = source.discover(model.model()).orElse(null);
        }
        catch (RuntimeException ex) {
            if (this.classifier.classify(ex).is(ReasonCode.NOT_FOUND)) {
                return new RoleLimits(role, model.model(), Status.MISSING, "the provider has no model by that name");
            }
            return new RoleLimits(role, model.model(), Status.UNVERIFIED,
                    "the provider could not be asked (" + ex.getClass().getSimpleName() + ")");
        }
        if (found == null) {
            return new RoleLimits(role, model.model(), Status.PROFILE_ONLY, "the provider publishes no limits");
        }
        return compare(role, model, found, this.providers.require(model.provider()));
    }

    static RoleLimits compare(ModelRole role, ResolvedModel model, DiscoveredLimits found, ProviderSupport support) {
        ModelProfile profile = model.profile();
        List<String> disabling = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        String provider = model.provider().name().toLowerCase(Locale.ROOT);
        if (found.id() != null && !found.id().equals(model.model())) {
            disabling.add("is an alias %s resolves to '%s'; name '%s' instead".formatted(provider, found.id(),
                    found.id()));
        }
        if (profile.digest() != null && !profile.digest().equals(found.digest())) {
            disabling.add(found.digest() == null
                    ? "is pinned to build %s, but %s reports no build for it".formatted(shortDigest(profile.digest()),
                            provider)
                    : "is build %s at %s, but its profile pins %s; pull the pinned build, or pin this one once the live suite passes on it"
                            .formatted(shortDigest(found.digest()), provider, shortDigest(profile.digest())));
        }
        if (found.contextWindow() != null) {
            if (profile.window() > found.contextWindow()) {
                disabling.add("is profiled with a %d-token window but serves %d".formatted(profile.window(),
                        found.contextWindow()));
            }
            else if (profile.contextWindow() != found.contextWindow()) {
                notes.add("is profiled with context-window %d but reports %d".formatted(profile.contextWindow(),
                        found.contextWindow()));
            }
        }
        if (found.maxOutputTokens() != null) {
            if (profile.maxOutputTokens() > found.maxOutputTokens()) {
                disabling.add("is profiled with %d output tokens but allows %d".formatted(profile.maxOutputTokens(),
                        found.maxOutputTokens()));
            }
            else if (profile.maxOutputTokens() != found.maxOutputTokens()) {
                notes.add("is profiled with max-output-tokens %d but reports %d".formatted(profile.maxOutputTokens(),
                        found.maxOutputTokens()));
            }
        }
        if (!found.capabilities().isEmpty()) {
            if (profile.thinking() != Thinking.NONE && !found.capabilities().contains("thinking")) {
                notes.add("is profiled as thinking but lists no thinking capability");
            }
            notes.addAll(support.missingCapabilities(model, found.capabilities()));
        }
        if (!disabling.isEmpty()) {
            return new RoleLimits(role, model.model(), Status.DISABLED, String.join("; ", disabling));
        }
        if (!notes.isEmpty()) {
            return new RoleLimits(role, model.model(), Status.MISMATCH, String.join("; ", notes));
        }
        return new RoleLimits(role, model.model(), Status.VERIFIED, "the provider agrees with the profile");
    }

    /** A digest as {@code ollama list} shows it: the first 12 hex digits. */
    private static String shortDigest(String digest) {
        int start = digest.indexOf(':') + 1;
        return digest.substring(0, Math.min(digest.length(), start + 12));
    }

    private void report(RoleLimits limits) {
        switch (limits.status()) {
            case DISABLED -> {
                log.error("Model '{}' for role {} is disabled: it {}. Its calls are refused until its name and its profile in models/profiles.yml or factory.models.profiles match what the provider serves",
                        limits.model(), limits.role(), limits.detail());
                this.listener.mismatch(limits.role(), limits.model(), true);
            }
            case MISMATCH -> {
                log.warn("Model '{}' for role {} {}", limits.model(), limits.role(), limits.detail());
                this.listener.mismatch(limits.role(), limits.model(), false);
            }
            case UNVERIFIED -> log.info("Model '{}' for role {} is unverified: {}", limits.model(), limits.role(),
                    limits.detail());
            case MISSING -> log.warn("Model '{}' for role {} is missing: {}. Pull it, or correct its name in factory.models",
                    limits.model(), limits.role(), limits.detail());
            default -> log.debug("Model '{}' for role {}: {}", limits.model(), limits.role(), limits.detail());
        }
    }
}
