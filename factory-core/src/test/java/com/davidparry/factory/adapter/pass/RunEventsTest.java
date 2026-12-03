package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.ObjectBoundEvent;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.PassReplies.NEEDS;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;

/** What Embabel's listeners hear of a run, the board events among them. */
@ScriptedFactoryTest
@Import(RunEventsTest.Bindings.class)
class RunEventsTest {

    @Autowired
    Runs runs;

    @Autowired
    ScriptedModels.Scripts scripts;

    @Autowired
    Bindings bindings;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void theRequirementsARunStartsWithAreHeardBoundToIt() {
        this.scripts.of(ModelProvider.OLLAMA).respondsWith(NEEDS);
        WorkId work = work();

        this.runs.start(RunRequest.of(work), REQUIREMENTS);

        assertThat(this.bindings.heard).filteredOn(bound -> bound.getProcessId().equals(work.value()))
                .filteredOn(bound -> bound.getValue() instanceof RequirementsDocument).singleElement()
                .satisfies(bound -> {
                    assertThat(bound.getName()).isEqualTo("it");
                    assertThat(((RequirementsDocument) bound.getValue()).text()).isEqualTo(REQUIREMENTS);
                });
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Bindings implements AgenticEventListener {

        final List<ObjectBoundEvent> heard = new CopyOnWriteArrayList<>();

        @Override
        public void onProcessEvent(AgentProcessEvent event) {
            if (event instanceof ObjectBoundEvent bound) {
                this.heard.add(bound);
            }
        }
    }
}
