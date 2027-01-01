package com.davidparry.factory.domain.assurance;

import java.util.List;
import java.util.Objects;

/** Absent text and lists in a model's reply read as empty. */
final class Texts {

    private Texts() {
    }

    static String of(String text) {
        return Objects.requireNonNullElse(text, "").strip();
    }

    static <T> List<T> of(List<T> items) {
        return Objects.requireNonNullElse(items, List.<T>of()).stream().filter(Objects::nonNull).toList();
    }
}
