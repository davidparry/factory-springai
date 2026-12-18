package com.davidparry.factory.cucumber;

import java.time.Duration;
import java.time.Instant;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.adapter.agent.NamedTool;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.TokenLedger;
import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.testsupport.FixtureHumanRules;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.ScriptedCheckout;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.factory.testsupport.ScriptedScreenModel;

/**
 * One application for every scenario, with scripted models behind both providers and the screen, a
 * daily dollar budget on Claude, and a per-call and daily one for the design agent on Claude, for
 * the scenarios that spend them. The fixture packs' human rules stay off until a scenario turns
 * them on, and send their links to a memory inbox. The intake's endpoints are on behind a run token,
 * for a deployment Grace Hopper owns. Session projection, fact-keyed knowledge and memory-pack
 * manifests are on, so every scenario runs the memory those flags select. No repository is checked
 * out; a scenario that goes through the test branch scripts the checkout's facts and test runs.
 */
@CucumberContextConfiguration
@SpringBootTest(classes = FactoryApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { "factory.models.cost-budgets.[claude-sonnet-5-5].per-day=25",
                "factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5].per-call=0.30",
                "factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5].per-day=5",
                "factory.hitl.inboxes.local.type=memory", "factory.intake.enabled=true",
                "factory.runs.token=" + IntakeSteps.TOKEN, "factory.governance.owner=Grace Hopper",
                "factory.memory.v2.session-projection.enabled=true", "factory.memory.v2.knowledge.enabled=true",
                "factory.memory.v2.manifests.enabled=true" })
@ActiveProfiles("local")
@Import({ ScriptedModels.class, CucumberSpringConfiguration.NoBackoff.class,
        CucumberSpringConfiguration.FreshRouting.class, CucumberSpringConfiguration.UnlistedTools.class,
        CucumberSpringConfiguration.CappedTools.class, CucumberSpringConfiguration.ScriptedScreen.class,
        FixtureHumanRules.Beans.class, ScriptedCheckout.Beans.class })
public class CucumberSpringConfiguration {

    /**
     * The local queue's poller never starts, so nothing drains what the intake's endpoints queue and
     * each intake scenario reads the queue itself. It would also spin on the sleeper that skips backoff.
     */
    @MockitoBean
    private IntakePoller localIntakePoller;

    /**
     * The screen's model, which every run's text now passes on its way to the agents. The screen
     * remembers its verdict on each text for the whole application, so a scenario that scripts one
     * uses text no other scenario sends.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class ScriptedScreen {

        @Bean
        ScriptedScreenModel scriptedScreenModel() {
            return new ScriptedScreenModel();
        }
    }

    /** A retry still happens, without the scenario waiting out its backoff. */
    @TestConfiguration(proxyBeanMethods = false)
    static class NoBackoff {

        @Bean
        @Primary
        Sleeper noBackoff() {
            return pause -> {
            };
        }
    }

    /**
     * A cooldown or the tokens spent in one scenario would steer the models of the next, because
     * every scenario shares the application. {@link RouterMemory#forget()} clears both.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class FreshRouting {

        @Bean
        RouterMemory routerMemory() {
            return new RouterMemory();
        }

        @Bean
        @Primary
        ModelHealth scenarioHealth(RouterMemory memory) {
            return memory.health;
        }

        @Bean
        @Primary
        TokenLedger scenarioLedger(RouterMemory memory) {
            return memory.ledger;
        }
    }

    /** A tool the application holds that no agent may call, for the scenario that names it. */
    @TestConfiguration(proxyBeanMethods = false)
    static class UnlistedTools {

        @Bean
        UnlistedTool deployTool() {
            return new UnlistedTool("deployTool");
        }
    }

    /** A pack tool any spec may list, for the scenario that caps its calls. */
    @TestConfiguration(proxyBeanMethods = false)
    static class CappedTools {

        @Bean
        SearchRequirementsTool searchRequirementsTool() {
            return new SearchRequirementsTool();
        }

        @Bean
        NamedTool searchRequirements(SearchRequirementsTool tool) {
            return new NamedTool(SearchRequirementsTool.ID, tool);
        }
    }

    /** What the router has learned: health on a clock of its own, and the tokens spent. */
    static final class RouterMemory {

        private final MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));

        private final ModelHealth health = new ModelHealth(this.clock);

        private final ReplaceableLedger ledger = new ReplaceableLedger();

        /** Ends every cooldown and reported headroom, and forgets every token spent. */
        void forget() {
            this.clock.advance(Duration.ofDays(1));
            this.ledger.spent = new InMemoryTokenLedger();
        }
    }

    private static final class ReplaceableLedger implements TokenLedger {

        private volatile TokenLedger spent = new InMemoryTokenLedger();

        @Override
        public void record(AgentId agent, String model, long tokens, long costMicros, Instant at) {
            this.spent.record(agent, model, tokens, costMicros, at);
        }

        @Override
        public Spend spentSince(String model, Instant since) {
            return this.spent.spentSince(model, since);
        }

        @Override
        public Spend spentSince(AgentId agent, String model, Instant since) {
            return this.spent.spentSince(agent, model, since);
        }
    }
}
