package com.davidparry.factory.specmcp.tools;

import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.Words;

/**
 * The arguments of one tool call. The server checks them against the tool's input schema before a handler
 * runs, so a value here already has the type the schema gives it; an absent value and a JSON null both
 * read as not given.
 */
final class Arguments {

    private final Map<String, Object> values;

    Arguments(Map<String, Object> values) {
        this.values = values == null ? Map.of() : values;
    }

    /** The text {@code name} holds, or null. */
    String text(String name) {
        return (String) this.values.get(name);
    }

    /** The text {@code name} holds, refused when it is not given. */
    String required(String name) {
        String value = text(name);
        if (value == null) {
            throw new SpecException("missing field `" + name + "`");
        }
        return value;
    }

    /** The texts {@code name} holds, empty when it is not given. */
    List<String> texts(String name) {
        return list(name).stream().map(String.class::cast).toList();
    }

    /** The texts {@code name} holds, or null when it is not given. */
    List<String> optionalTexts(String name) {
        return this.values.get(name) == null ? null : texts(name);
    }

    /** The object {@code name} holds as arguments of its own, with nothing given when it is not given. */
    @SuppressWarnings("unchecked")
    Arguments object(String name) {
        return new Arguments((Map<String, Object>) this.values.get(name));
    }

    /** The numbers {@code name} holds, empty when it is not given. */
    List<Long> numbers(String name) {
        return list(name).stream().map(value -> ((Number) value).longValue()).toList();
    }

    /** The objects {@code name} holds, each as arguments of its own. */
    List<Arguments> objects(String name) {
        return list(name).stream().map(value -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> members = (Map<String, Object>) value;
            return new Arguments(members);
        }).toList();
    }

    /** The number {@code name} holds, refused when it is not given. */
    long number(String name) {
        Object value = this.values.get(name);
        if (value == null) {
            throw new SpecException("missing field `" + name + "`");
        }
        return ((Number) value).longValue();
    }

    /** The number {@code name} holds, or null when it is not given. */
    Long optionalNumber(String name) {
        Object value = this.values.get(name);
        return value == null ? null : ((Number) value).longValue();
    }

    /** Whether {@code name} holds true. */
    boolean flag(String name) {
        return Boolean.TRUE.equals(this.values.get(name));
    }

    /** The truth value {@code name} holds, or null. */
    Boolean optionalFlag(String name) {
        return (Boolean) this.values.get(name);
    }

    /** Who {@code by} names: null when it is not given or blank, refused when it is neither party. */
    Acceptance.By by() {
        String by = text("by");
        return by == null || Words.isBlank(by) ? null : Acceptance.By.parse(by);
    }

    private List<?> list(String name) {
        Object value = this.values.get(name);
        return value == null ? List.of() : (List<?>) value;
    }
}
