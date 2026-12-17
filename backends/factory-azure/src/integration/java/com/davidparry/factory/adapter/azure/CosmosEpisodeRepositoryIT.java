package com.davidparry.factory.adapter.azure;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.EpisodeRepositoryContract;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CosmosEpisodeRepositoryIT extends EpisodeRepositoryContract {

    @Override
    protected EpisodeRepository newRepository() {
        return new CosmosEpisodeRepository(FlociAzure.freshContainers());
    }

    @Test
    void episodesWhoseDatabaseIsGoneFailNamingTheStepAndNotTheLesson() {
        EpisodeRepository repository = new CosmosEpisodeRepository(FlociAzure.missingContainers());
        Episode episode = new Episode(SCOPE, AGENT, 1, new WorkId("work-1"), new StepKey("readiness#1"), 1, 1,
                EpisodeOutcome.FAILED, "fatal:refused", List.of(2L), "SECRET_SUMMARY", "SECRET_LESSON", List.of(),
                ENDED);

        assertThatIllegalStateException().isThrownBy(() -> repository.record(episode))
                .withMessage("The episode of step 'readiness#1' of work 'work-1' could not be written")
                .withMessageNotContaining("SECRET");
        assertThatIllegalStateException().isThrownBy(() -> repository.query(new EpisodeQuery(SCOPE, AGENT, 1, 3)))
                .withMessage("The episodes of agent 'readiness' could not be read");
    }
}
