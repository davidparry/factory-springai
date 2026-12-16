package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * What this process has learned about each model from its calls: whether it is cooling down after
 * a failure, whether a check took it out of routing, and how many tokens its provider last said
 * were left. A cooldown on a provider, for a rejected key or a spend limit, covers every model on it.
 */
public final class ModelHealth {

    /** Left alone until {@code until} because of {@code reason}, a failure code such as {@code rate-limited}. */
    public record Cooling(Instant until, String reason) {

        public Cooling {
            Objects.requireNonNull(until, "until");
            Objects.requireNonNull(reason, "reason");
        }
    }

    /** Out of routing since {@code since}, because of {@code reason}, until a later check passes it. */
    public record Dropped(Instant since, String reason) {

        public Dropped {
            Objects.requireNonNull(since, "since");
            Objects.requireNonNull(reason, "reason");
        }
    }

    private record Headroom(long tokens, Instant until) {
    }

    private final Clock clock;

    private final Map<String, Cooling> models = new ConcurrentHashMap<>();

    private final Map<String, Dropped> dropped = new ConcurrentHashMap<>();

    private final Map<ModelProvider, Cooling> providers = new ConcurrentHashMap<>();

    private final Map<String, Headroom> headroom = new ConcurrentHashMap<>();

    public ModelHealth(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Leaves {@code model} alone for {@code duration}, unless it is already cooling for longer. */
    public void coolDown(ResolvedModel model, Duration duration, String reason) {
        this.models.merge(model.key(), new Cooling(this.clock.instant().plus(duration), reason), ModelHealth::later);
    }

    /**
     * Leaves every model on {@code provider} alone for {@code duration}. Returns {@code true} when the
     * provider was not cooling already, so its cause is logged once.
     */
    public boolean coolDown(ModelProvider provider, Duration duration, String reason) {
        Instant now = this.clock.instant();
        Cooling next = new Cooling(now.plus(duration), reason);
        boolean[] fresh = new boolean[1];
        this.providers.compute(provider, (key, previous) -> {
            fresh[0] = previous == null || !previous.until().isAfter(now);
            return previous == null ? next : later(previous, next);
        });
        return fresh[0];
    }

    /** The cooldown on the model or its provider that ends last, if either is still running. */
    public Optional<Cooling> cooling(ResolvedModel model) {
        Instant now = this.clock.instant();
        return Stream.of(this.models.get(model.key()), this.providers.get(model.provider()))
                .filter(Objects::nonNull)
                .filter(cooling -> cooling.until().isAfter(now))
                .reduce(ModelHealth::later);
    }

    /** Takes {@code model} out of routing because of {@code reason}, from now until {@link #restore}. */
    public void drop(ResolvedModel model, String reason) {
        this.dropped.put(model.key(), new Dropped(this.clock.instant(), reason));
    }

    /** Puts {@code model} back into routing; nothing when it was not out. */
    public void restore(ResolvedModel model) {
        this.dropped.remove(model.key());
    }

    /** Why and since when {@code model} is out of routing, if it is. */
    public Optional<Dropped> dropped(ResolvedModel model) {
        return Optional.ofNullable(this.dropped.get(model.key()));
    }

    /** What the provider reported after a call: {@code tokens} left until {@code reset} from now. */
    public void headroom(ResolvedModel model, long tokens, Duration reset) {
        this.headroom.put(model.key(), new Headroom(Math.max(0, tokens), this.clock.instant().plus(reset)));
    }

    /** The tokens the provider last reported left, while its reset time is still ahead. */
    public OptionalLong headroom(ResolvedModel model) {
        Headroom known = this.headroom.get(model.key());
        return known == null || !known.until().isAfter(this.clock.instant()) ? OptionalLong.empty()
                : OptionalLong.of(known.tokens());
    }

    private static Cooling later(Cooling a, Cooling b) {
        return b.until().isAfter(a.until()) ? b : a;
    }
}
