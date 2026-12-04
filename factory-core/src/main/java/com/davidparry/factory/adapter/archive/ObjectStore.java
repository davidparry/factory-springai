package com.davidparry.factory.adapter.archive;

import java.util.Optional;

/**
 * Text objects by bucket and key, such as the run archive in S3 or Cloud Storage. The first write
 * to a bucket creates it, a later write to a key replaces what it held, and reading a key or
 * bucket never written finds nothing rather than failing.
 *
 * <p>The run archive keys each object by its work id and stores a summary of the completed run and
 * its blackboard as the body.
 */
public interface ObjectStore {

    /** Writes {@code body} under {@code key} in {@code bucket}, replacing what the key held. */
    void put(String bucket, String key, String body);

    /**
     * The text stored under {@code key} in {@code bucket}, exactly as written, or empty when
     * nothing was written there.
     */
    Optional<String> get(String bucket, String key);
}
