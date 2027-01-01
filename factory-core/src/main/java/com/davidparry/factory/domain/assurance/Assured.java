package com.davidparry.factory.domain.assurance;

/**
 * The mark a run started under assurance carries on its board. A run without it, such as one that
 * was already waiting before assurance was turned on, keeps the route it started on.
 */
public record Assured(int version) {

    public static final Assured CURRENT = new Assured(1);
}
