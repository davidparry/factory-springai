package com.davidparry.factory.adapter.archive;

import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunArchive;

/**
 * The {@link RunArchive} used when the archive backend is not {@code local}: one object per work
 * in the {@code factory.archive.bucket} bucket, keyed by the work id. The body is the summary of
 * the completed run and its blackboard that the caller already built; a missing body is stored as
 * empty text.
 */
public final class ObjectRunArchive implements RunArchive {

    private final ObjectStore objects;

    private final String bucket;

    public ObjectRunArchive(ObjectStore objects, String bucket) {
        this.objects = Objects.requireNonNull(objects, "objects");
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("An archive needs a bucket");
        }
        this.bucket = bucket;
    }

    @Override
    public void store(WorkId work, String body) {
        this.objects.put(this.bucket, work.value(), body == null ? "" : body);
    }

    @Override
    public Optional<String> read(WorkId work) {
        return this.objects.get(this.bucket, work.value());
    }
}
