package com.davidparry.factory.adapter.memory;

import java.util.List;

/**
 * What a snapshot store can say about the processes it holds without restoring them: which are
 * waiting, for the sweeper that ends a wait nobody answered in time.
 */
@FunctionalInterface
public interface SnapshotIndex {

    /** The ids of the processes whose newest snapshot is {@code WAITING}. */
    List<String> waiting();
}
