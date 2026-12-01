package com.davidparry.factory.contract;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.archive.ObjectStore;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every {@link ObjectStore} adapter must do: read back what was written, character for
 * character, let a second write to a key replace the first, and keep keys that share a prefix apart.
 * Each adapter's test extends this class and supplies a store through {@link #newStore}, and every
 * test writes to a bucket of its own. A bucket is created by the first write to it, and reading what
 * was never written is empty, not an error.
 */
public abstract class ObjectStoreContract {

    /** A store on the backend under test. */
    protected abstract ObjectStore newStore();

    @Test
    void aWrittenObjectIsReadBack() {
        ObjectStore store = newStore();
        String bucket = unique("bucket");

        store.put(bucket, "work-1/requirements.md", "requirements\nMust charge in EUR.\n");

        assertThat(store.get(bucket, "work-1/requirements.md")).contains("requirements\nMust charge in EUR.\n");
    }

    @Test
    void aKeyNeverWrittenReadsEmpty() {
        ObjectStore store = newStore();
        String bucket = unique("bucket");
        store.put(bucket, "work-1/requirements.md", "requirements");

        assertThat(store.get(bucket, "work-2/requirements.md")).isEmpty();
    }

    @Test
    void aBucketNeverWrittenReadsEmpty() {
        assertThat(newStore().get(unique("bucket"), "work-1/requirements.md")).isEmpty();
    }

    @Test
    void aSecondWriteReplacesTheFirst() {
        ObjectStore store = newStore();
        String bucket = unique("bucket");

        store.put(bucket, "work-1/run.json", "{\"status\":\"RUNNING\"}");
        store.put(bucket, "work-1/run.json", "{\"status\":\"COMPLETED\"}");

        assertThat(store.get(bucket, "work-1/run.json")).contains("{\"status\":\"COMPLETED\"}");
    }

    @Test
    void keysSharingAPrefixAreKeptApart() {
        ObjectStore store = newStore();
        String bucket = unique("bucket");

        store.put(bucket, "work-1/requirements.md", "requirements");
        store.put(bucket, "work-1/requirements.md.bak", "backup");

        assertThat(store.get(bucket, "work-1/requirements.md")).contains("requirements");
        assertThat(store.get(bucket, "work-1/requirements.md.bak")).contains("backup");
    }

    @Test
    void textKeepsItsExactCharacters() {
        ObjectStore store = newStore();
        String bucket = unique("bucket");
        String body = "Müssen in € abrechnen.\r\n\t\"Zeile 2\"\n";

        store.put(bucket, "work-1/requirements.md", body);

        assertThat(store.get(bucket, "work-1/requirements.md")).contains(body);
    }
}
