package com.davidparry.factory.adapter.mongodb;

import com.davidparry.factory.contract.EpisodeRepositoryContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

class MongoEpisodeRepositoryIT extends EpisodeRepositoryContract {

    @Override
    protected EpisodeRepository newRepository() {
        MongoServer.clear();
        return new MongoEpisodeRepository(MongoServer.collections());
    }
}
