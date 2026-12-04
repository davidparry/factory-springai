package com.davidparry.factory.cucumber;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcessRepository;
import com.embabel.agent.core.persistence.BlackboardEntrySerializer;
import com.embabel.agent.spi.config.spring.AgentProcessPersistenceProperties;
import com.embabel.agent.spi.config.spring.ProcessRepositoryProperties;
import com.embabel.agent.spi.persistence.AgentProcessPersistence;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.support.InMemoryAgentProcessRepository;
import com.embabel.common.util.EmbabelObjectMapperHolder;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.adapter.llm.InMemorySpendStore;
import com.davidparry.factory.adapter.llm.ModelCooldowns;
import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.StepTools;
import com.davidparry.factory.config.ModelsProperties;
import com.davidparry.factory.testsupport.FixtureHumanRules;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.factory.testsupport.ScriptedScreen;

/**
 * One application for every scenario, with every model scripted, the screen's decision service
 * scripted, retries that wait a millisecond, and a daily dollar budget for the design agent on
 * Claude, for the scenarios that spend it. The fixture packs' human rules stay off until a scenario
 * turns them on, and send their links to a memory inbox. What one scenario leaves behind that would
 * steer the next, {@link Scenarios} forgets before each.
 */
@CucumberContextConfiguration
@SpringBootTest(classes = FactoryApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { "factory.runs.retry.backoff-millis=1", "factory.runs.retry.backoff-multiplier=1.1",
                "factory.runs.retry.backoff-max-interval=2",
                "factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5].per-day=5",
                "factory.hitl.inboxes.local.type=memory",
                "embabel.models.decision.roles.screen=" + ScriptedScreen.NAME })
@ActiveProfiles("local")
@Import({ ScriptedModels.class, FixtureHumanRules.Beans.class, CucumberSpringConfiguration.ScenarioBeans.class })
public class CucumberSpringConfiguration {

    @TestConfiguration(proxyBeanMethods = false)
    static class ScenarioBeans {

        @Bean
        Scenarios scenarios() {
            return new Scenarios();
        }

        @Bean(ScriptedScreen.NAME)
        ScriptedScreen scriptedScreen(Scenarios scenarios) {
            return scenarios.screen;
        }

        @Bean
        StepSpend stepSpend(Scenarios scenarios) {
            return scenarios.steps;
        }

        /** A tool the application holds that no agent pack lists, for the scenario that names it. */
        @Bean
        UnlistedTool deployTool() {
            return new UnlistedTool("deployTool");
        }

        @Bean
        @Primary
        ModelCooldowns scenarioCooldowns(Scenarios scenarios, ModelsProperties models) {
            return new ModelCooldowns(scenarios.clock, models.cooldown());
        }

        @Bean
        @Primary
        SpendStore scenarioSpend(Scenarios scenarios) {
            return scenarios.spend;
        }

        @Bean
        @Primary
        StepTools scenarioTools(@Qualifier("stepTools") StepTools tools, Scenarios scenarios) {
            return (runner, pack, context) -> tools.equip(runner, scenarios.equipping(pack), context);
        }

        /**
         * Embabel's repository as it builds it, over a runtime repository a scenario can empty, so a
         * restart loses the live processes and keeps the snapshot store.
         */
        @Bean
        @Primary
        AgentProcessRepository scenarioProcesses(Scenarios scenarios, ProcessRepositoryProperties repository,
                AgentProcessPersistenceProperties persistence, AgentProcessSnapshotStore snapshots,
                ObjectProvider<BlackboardEntrySerializer> serializers, EmbabelObjectMapperHolder mapper,
                ObjectProvider<AgentPlatform> platform) {
            scenarios.live = new InMemoryAgentProcessRepository(repository);
            return AgentProcessPersistence.INSTANCE.persistentRepository(scenarios.live, snapshots, mapper.get(),
                    () -> platform.getObject().agents(), () -> platform.getObject().getPlatformServices(),
                    persistence.resolveCheckpointPolicy(), serializers.orderedStream().toList(),
                    java.time.Clock.systemUTC());
        }
    }

    /**
     * What a scenario leaves behind in the shared application: cooldowns on a clock of their own,
     * the spend, the screen's script, the step costs seen, tool minimums and the live processes.
     */
    static final class Scenarios {

        final MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));

        final ForgettableSpend spend = new ForgettableSpend();

        final ScriptedScreen screen = new ScriptedScreen();

        final StepSpend steps = new StepSpend();

        private final Map<String, Map<String, Integer>> minimums = new ConcurrentHashMap<>();

        private final Set<String> stopping = ConcurrentHashMap.newKeySet();

        private InMemoryAgentProcessRepository live;

        /** Ends every cooldown, forgets the spend, the screen's script, every tool minimum and stop. */
        void forget() {
            this.clock.advance(Duration.ofDays(1));
            this.spend.forget();
            this.screen.reset();
            this.minimums.clear();
            this.stopping.clear();
        }

        /** Stops the thread running the next try of {@code agent}'s step, as a restart does. */
        void stopAt(String agent) {
            this.stopping.add(agent);
        }

        /**
         * Drops every live process, as a restart does, and keeps the snapshot store, which stands for
         * the board backend a deployment keeps snapshots in.
         */
        void restart() {
            this.live.clear();
        }

        /** Makes {@code agent}'s replies need {@code calls} calls to the tools of pack tool {@code tool}. */
        void require(String agent, String tool, int calls) {
            this.minimums.computeIfAbsent(agent, ignored -> new ConcurrentHashMap<>()).put(tool, calls);
        }

        /** {@code pack} with the tool minimums a scenario added, as its step's try is equipped. */
        AgentPack equipping(AgentPack pack) {
            if (this.stopping.remove(pack.id().value())) {
                throw new Restart();
            }
            Map<String, Integer> extra = this.minimums.get(pack.id().value());
            if (extra == null) {
                return pack;
            }
            Map<String, Integer> minimums = new HashMap<>(pack.toolMinimums());
            minimums.putAll(extra);
            return new AgentPack(pack.id(), pack.role(), pack.scope(), pack.tools(), minimums, pack.longTerm(),
                    pack.human(), pack.directory(), pack.systemPrompt());
        }
    }

    /** What a restart does to the thread running a step: nothing catches it, and the step never ends. */
    static final class Restart extends Error {

        Restart() {
            super("The factory restarted", null, false, false);
        }
    }

    /** A spend store a scenario can empty. */
    static final class ForgettableSpend implements SpendStore {

        private volatile InMemorySpendStore spent = new InMemorySpendStore();

        void forget() {
            this.spent = new InMemorySpendStore();
        }

        @Override
        public void add(String key, Instant at, long tokens, long costMicros) {
            this.spent.add(key, at, tokens, costMicros);
        }

        @Override
        public List<Entry> since(String key, Instant since) {
            return this.spent.since(key, since);
        }
    }
}
