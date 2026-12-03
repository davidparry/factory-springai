package com.davidparry.factory.testsupport;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.davidparry.factory.adapter.human.AnswerForm;
import com.davidparry.factory.adapter.human.MarkdownPage;
import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.run.Runs;

/**
 * The design step's failure rule, which asks the team, a clock the tests move, and {@link HeldRuns}
 * to start runs the rule holds. Tests import it with the team's inbox in memory, so they share one
 * context.
 */
@TestConfiguration(proxyBeanMethods = false)
public class DesignFailureRules {

    /** The page the rule shows. */
    public static final String MARKDOWN = "Step **{{step}}** failed: {{reason}}.";

    @Bean
    @Primary
    HumanRulebook failureRules() {
        AnswerForm form = AnswerForm.of(List.of("proceed", "needs-info", "reject"), null, null, null);
        AskRule rule = new AskRule(1, new AskCondition.Failed(), new HumanPage(MARKDOWN, MarkdownPage.compile(MARKDOWN),
                AskKind.FAILURE.outcomes(), form.schema(), form.ui()), List.of());
        return HumanRulebook.of(Map.of(AgentId.DESIGN_COMPONENTS, new HumanRules(List.of(rule), List.of("team"),
                null, 2)));
    }

    @Bean
    @Primary
    MutableClock movableClock() {
        return new MutableClock(Instant.parse("2026-11-30T09:00:00Z"));
    }

    @Bean
    HeldRuns heldRuns(Runs runs, ScriptedModels.Scripts scripts, MemoryInbox.Deliveries deliveries) {
        return new HeldRuns(runs, scripts, deliveries);
    }
}
