package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class EpisodesReferenceTest {

    @Test
    void anAgentIsShownAtLeastOneEpisode() {
        assertThat(new EpisodesReference(EpisodesReference.DEFAULT_LIMIT).limit()).isEqualTo(3);
        assertThat(new EpisodesReference(EpisodesReference.DEFAULT_LIMIT).staged()).isFalse();
        assertThat(new EpisodesReference(2, true).staged()).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> new EpisodesReference(0))
                .withMessage("An episodes limit is at least 1, not 0");
    }
}
