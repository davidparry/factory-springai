package com.davidparry.factory.adapter.jdbc;

import com.davidparry.factory.contract.EpisodeRepositoryContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

class JdbcEpisodeRepositoryIT extends EpisodeRepositoryContract {

    @Override
    protected EpisodeRepository newRepository() {
        return JdbcMemoryDatabase.episodeRepository();
    }
}
