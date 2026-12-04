package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class RunArchiveTest {

    @Test
    void theLocalArchiveKeepsNothingBecauseTheProcessIsTheRecord() {
        RunArchive archive = RunArchive.none();
        WorkId work = new WorkId("REQ-1");

        archive.store(work, "{\"requirements\":[]}");

        assertThat(archive.read(work)).isEmpty();
    }
}
