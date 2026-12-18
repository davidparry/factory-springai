package com.davidparry.factory.specmcp.project;

import java.util.List;
import java.util.Map;

/** A list or map the data definitions left out read as empty, so no caller checks for null. */
final class Lists {

    private Lists() {
    }

    static <T> List<T> of(List<T> value) {
        return value == null ? List.of() : List.copyOf(value);
    }

    static <K, V> Map<K, V> of(Map<K, V> value) {
        return value == null ? Map.of() : Map.copyOf(value);
    }
}
