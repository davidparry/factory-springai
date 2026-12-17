package com.davidparry.factory.contract;

import com.davidparry.factory.adapter.memory.InMemoryEpisodeRepository;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

class InMemoryEpisodeRepositoryTest extends EpisodeRepositoryContract {

    @Override
    protected EpisodeRepository newRepository() {
        return new InMemoryEpisodeRepository();
    }
}
