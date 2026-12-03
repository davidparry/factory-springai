package com.davidparry.factory.adapter.azure;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.ContextRepositoryContract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CosmosContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newContexts() {
        return new CheckedContexts(
                new CosmosContexts(FlociAzure.freshContainers(), new ContextCodec(JsonMapper.builder().build())));
    }

    @Test
    void aContextCosmosCannotHoldIsRefusedWithoutItsContent() {
        ContextRepository contexts = newContexts();
        Context context = contexts.createWithId("product:large");
        context.addObject("SECRET_PAYLOAD" + "x".repeat(2 * 1024 * 1024));

        assertThatIllegalArgumentException().isThrownBy(() -> contexts.save(context))
                .withMessageStartingWith("Memory context product:large holds a document of")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThat(contexts.findById("product:large").getObjects()).isEmpty();
    }
}
