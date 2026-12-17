package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.contract.EpisodeRepositoryContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

class DynamoEpisodeRepositoryIT extends EpisodeRepositoryContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected EpisodeRepository newRepository() {
        return new DynamoEpisodeRepository(this.opened.add(FlociAws.freshTables()));
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
