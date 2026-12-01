package com.davidparry.factory.domain.improvement;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PublishResultTest {

    @Test
    void aResultNamesThePullRequestOrSaysWhyThereIsNone() {
        PublishResult opened = PublishResult.opened("https://github.com/davidparry/factory-springai/pull/9");
        PublishResult skipped = PublishResult.skipped("git publishing is off");

        assertThat(opened.url()).endsWith("/pull/9");
        assertThat(opened.note()).isNull();
        assertThat(skipped.url()).isNull();
        assertThat(skipped.note()).isEqualTo("git publishing is off");
        assertThat(new PublishResult(" ", "kept").url()).isNull();
    }

    @Test
    void aResultWithNeitherIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PublishResult(" ", null))
                .withMessageContaining("url or a note");
    }
}
