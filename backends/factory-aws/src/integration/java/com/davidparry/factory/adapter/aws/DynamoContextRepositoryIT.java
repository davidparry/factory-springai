package com.davidparry.factory.adapter.aws;

import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.contract.ContextRepositoryContract;

import static org.assertj.core.api.Assertions.assertThat;

class DynamoContextRepositoryIT extends ContextRepositoryContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected ContextRepository newContexts() {
        return new CheckedContexts(new DynamoContexts(this.opened.add(FlociAws.freshTables()),
                new ContextCodec(JsonMapper.builder().build())));
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }

    @Test
    void aContextLargerThanOneItemIsKeptWholeAcrossSaves() {
        ContextRepository contexts = newContexts();
        Context context = contexts.createWithId("product:large");
        IntStream.range(0, 3000)
                .forEach(i -> context.addObject(PriorAnswer.person("Q: %d? A: %s".formatted(i, "y".repeat(200)))));

        Context saved = contexts.save(context);
        saved.addObject(PriorAnswer.person("Q: last? A: yes"));
        contexts.save(saved);

        assertThat(contexts.findById("product:large").getObjects()).hasSize(3001)
                .startsWith(PriorAnswer.person("Q: 0? A: " + "y".repeat(200)))
                .endsWith(PriorAnswer.person("Q: last? A: yes"));
    }
}
