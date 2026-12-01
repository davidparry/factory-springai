package com.davidparry.factory.domain.memory;

/**
 * Which entries of a read are kept first when the read does not fit. The prompt always shows the
 * kept entries oldest first.
 */
public enum ReadOrder {

    NEWEST_FIRST,

    OLDEST_FIRST
}
