package com.davidparry.factory.domain.memory;

/**
 * How much of a slice an agent draws: only the newest visible entry, or every visible entry, oldest
 * first.
 */
public enum ReadMode {
    LATEST, ALL
}
