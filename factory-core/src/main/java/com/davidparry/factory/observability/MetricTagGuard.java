package com.davidparry.factory.observability;

import java.util.List;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.config.MeterFilterReply;

/**
 * Keeps unbounded tag keys off application meters.
 *
 * <p>Two layers on purpose. {@link #requireLowCardinality} fails loudly and is what tests and
 * call sites use, so a bad tag never reaches review. {@link #denyHighCardinality()} is the
 * registry-level net that drops the meter instead of throwing, because a metrics mistake must not
 * take down a request in production.
 */
public final class MetricTagGuard {

    private MetricTagGuard() {
    }

    /**
     * The tag keys outside {@link AppMeters#ALLOWED_TAG_KEYS}, or none when the meter's name does
     * not start with {@link AppMeters#PREFIX}.
     */
    public static List<String> disallowedTagKeys(String meterName, Iterable<Tag> tags) {
        if (!meterName.startsWith(AppMeters.PREFIX)) {
            return List.of();
        }
        List<String> disallowed = new java.util.ArrayList<>();
        for (Tag tag : tags) {
            if (!AppMeters.ALLOWED_TAG_KEYS.contains(tag.getKey())) {
                disallowed.add(tag.getKey());
            }
        }
        return List.copyOf(disallowed);
    }

    /** Throws {@link IllegalArgumentException} naming every disallowed key and the allowed ones. */
    public static void requireLowCardinality(String meterName, Iterable<Tag> tags) {
        List<String> disallowed = disallowedTagKeys(meterName, tags);
        if (!disallowed.isEmpty()) {
            throw new IllegalArgumentException("Meter '%s' carries high-cardinality tag keys %s; allowed keys are %s"
                    .formatted(meterName, disallowed, AppMeters.ALLOWED_TAG_KEYS.stream().sorted().toList()));
        }
    }

    /** A registry filter that drops a meter with a disallowed key instead of throwing. */
    public static MeterFilter denyHighCardinality() {
        return new MeterFilter() {
            @Override
            public MeterFilterReply accept(Meter.Id id) {
                return disallowedTagKeys(id.getName(), id.getTags()).isEmpty()
                        ? MeterFilterReply.NEUTRAL
                        : MeterFilterReply.DENY;
            }
        };
    }
}
