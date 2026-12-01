package com.davidparry.factory.adapter.redis;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.contract.SpendStoreContract;

class RedisSpendStoreIT extends SpendStoreContract {

    @Override
    protected SpendStore newStore() {
        return new RedisSpendStore(RedisServer.template(), "factory");
    }
}
