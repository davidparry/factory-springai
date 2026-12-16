package com.davidparry.factory.adapter.pass;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.AdditionalAnswers;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;
import org.yaml.snakeyaml.Yaml;

import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcessRepository;

import com.davidparry.factory.adapter.human.HumanLinks;
import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.HumanRequestStatus;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.PassReplies.application;
import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.NEEDS;
import static com.davidparry.factory.testsupport.PassReplies.PLAN;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REPORT;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static com.davidparry.factory.testsupport.PassReplies.technical;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

/**
 * A run that a pack's {@code human} rules hold for a person: a review of the component draft, a
 * decision on a step that failed, and one on failures in a row, answered through the request's link.
 */
@ScriptedFactoryTest
@TestPropertySource(properties = "factory.hitl.inboxes.team.type=memory")
@Import(HumanReviewTest.Rules.class)
class HumanReviewTest {

    @Autowired
    Runs runs;

    @Autowired
    HumanDesk desk;

    @Autowired
    WaitSweeper sweeper;

    @Autowired
    AgentPlatform platform;

    @Autowired
    MemoryInbox.Deliveries deliveries;

    @Autowired
    MutableClock clock;

    @Autowired
    AgentProcessRepository processes;

    @Autowired
    RequestTokens tokens;

    @Autowired
    HumanLinks links;

    @Autowired
    HumanRequests requests;

    @Autowired
    HumanNotifier notifier;

    @Autowired
    RunLocks locks;

    @Autowired
    ScriptedModels.Scripts scripts;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void aReviewHoldsTheRunUntilAPersonApprovesIt() {
        decision().respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        WorkId work = work();

        RunResult waiting = this.runs.start(RunRequest.of(work).at(application()), REQUIREMENTS);

        assertThat(waiting.state().status()).isEqualTo(RunStatus.WAITING);
        assertThat(waiting.state().reason()).isEqualTo("awaiting-approval");
        assertThat(waiting.state().step()).isEqualTo("design.components#1");
        String token = token(work);
        HumanDesk.Found found = this.desk.find(token).orElseThrow();
        assertThat(found.status()).isEqualTo(HumanRequestStatus.OPEN);
        assertThat(found.request().agent()).isEqualTo("design.components");
        assertThat(found.request().outcomes()).containsExactly("approve", "needs-info", "reject");
        assertThat(found.request().contentHtml()).contains("billing");
        assertThat(this.desk.requests(work)).singleElement().satisfies(overview -> {
            assertThat(overview.status()).isEqualTo(HumanRequestStatus.OPEN);
            assertThat(overview.decision()).isEmpty();
        });

        HumanDesk.Decided decided = this.desk.decide(token, answer("k1", "approve", ""));

        assertThat(decided).isInstanceOf(HumanDesk.Decided.Recorded.class);
        assertThat(this.runs.resume(work).state().status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.desk.find(token)).map(HumanDesk.Found::status).contains(HumanRequestStatus.ANSWERED);
        assertThat(this.desk.decide(token, answer("k1", "approve", ""))).isInstanceOf(HumanDesk.Decided.Replayed.class);
        assertThat(this.desk.decide(token, new HumanDesk.Submission("k1", "other", "reject", "", "{}")))
                .isInstanceOf(HumanDesk.Decided.KeyReused.class);
        assertThat(this.desk.decide(token, answer("k2", "reject", ""))).isInstanceOf(HumanDesk.Decided.Answered.class);
    }

    @Test
    void aNoteSendsTheStepBackWithItAndARejectFailsTheRun() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT).respondsWith(DRAFT);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);

        this.desk.decide(token(work), answer("k1", "needs-info", "Keep refunds out of billing."));
        RunResult again = this.runs.resume(work);

        assertThat(again.state().status()).isEqualTo(RunStatus.WAITING);
        assertThat(design().lastPrompt().getContents()).contains("Keep refunds out of billing.");
        List<HumanDesk.Overview> requests = this.desk.requests(work);
        assertThat(requests).extracting(HumanDesk.Overview::status).containsExactly(HumanRequestStatus.ANSWERED,
                HumanRequestStatus.OPEN);

        this.desk.decide(newToken(work, requests.getLast().request()), answer("k2", "reject", "Not this."));

        RunState rejected = this.runs.resume(work).state();
        assertThat(rejected.status()).isEqualTo(RunStatus.FAILED);
        assertThat(rejected.reason()).isEqualTo(PersonRequest.REJECTED);
    }

    @Test
    void aStepSentBackAsOftenAsItsPackAllowsEscalates() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT).respondsWith(DRAFT).respondsWith(DRAFT);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);
        this.desk.decide(token(work), answer("k1", "needs-info", "Again."));
        this.runs.resume(work);
        HumanRequest second = this.desk.requests(work).getLast().request();

        this.desk.decide(newToken(work, second), answer("k2", "needs-info", "Once more."));
        RunState escalated = this.runs.resume(work).state();

        assertThat(escalated.status()).isEqualTo(RunStatus.ESCALATED);
        assertThat(escalated.reason()).isEqualTo(HumanRequests.RERUNS_EXHAUSTED);
    }

    @Test
    void anOutcomeTheRequestDoesNotOfferAndATokenThatOpensNothingAreNotRecorded() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);
        String token = token(work);

        assertThat(this.desk.decide(token, answer("k1", "proceed", ""))).isInstanceOfSatisfying(
                HumanDesk.Decided.Refused.class, refused -> assertThat(refused.field()).isEqualTo("outcome"));
        assertThat(this.desk.decide("not-a-token", answer("k1", "approve", "")))
                .isInstanceOf(HumanDesk.Decided.NotFound.class);
        assertThat(this.desk.find("not-a-token")).isEmpty();
        assertThat(this.desk.find(token)).map(HumanDesk.Found::status).contains(HumanRequestStatus.OPEN);
    }

    @Test
    void aNewLinkReplacesTheOldOne() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);
        String old = token(work);
        HumanRequest request = this.desk.find(old).orElseThrow().request();

        HumanDesk.Reissued reissued = this.desk.reissue(work, request.id()).orElseThrow();

        assertThat(reissued.status()).isEqualTo(HumanRequestStatus.OPEN);
        String fresh = reissued.link().substring(reissued.link().indexOf('#') + 1);
        assertThat(this.desk.find(old)).isEmpty();
        assertThat(this.desk.find(fresh)).map(HumanDesk.Found::status).contains(HumanRequestStatus.OPEN);
        assertThat(this.desk.reissue(work, "no-such-request")).isEmpty();
        assertThat(this.desk.reissue(work(), request.id())).isEmpty();
        assertThat(this.desk.requests(work())).isEmpty();

        this.desk.decide(fresh, answer("k1", "reject", ""));
        assertThat(this.desk.reissue(work, request.id())).hasValueSatisfying(answered -> {
            assertThat(answered.status()).isEqualTo(HumanRequestStatus.ANSWERED);
            assertThat(answered.link()).isNull();
        });
    }

    @Test
    void anUnansweredRequestExpiresAndTheSweepEscalatesItsRun() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);
        String token = token(work);
        assertThat(this.desk.expire(List.of(this.platform.getAgentProcess(work.value())))).as("nothing is overdue yet")
                .isEmpty();

        this.clock.advance(HumanRules.DEFAULT_EXPIRES.plusMinutes(1));

        assertThat(this.desk.find(token)).map(HumanDesk.Found::status).contains(HumanRequestStatus.EXPIRED);
        assertThat(this.desk.decide(token, answer("k1", "approve", ""))).isInstanceOf(HumanDesk.Decided.Expired.class);
        assertThat(this.sweeper.sweep()).as("every run still waiting has expired").isPositive();
        RunState expired = eventually(() -> this.runs.state(work).filter(state -> state.status() != RunStatus.WAITING
                && state.status() != RunStatus.RUNNING));
        assertThat(expired.status()).isEqualTo(RunStatus.ESCALATED);
        assertThat(expired.reason()).isEqualTo(PersonRequest.EXPIRED);
    }

    @Test
    void aFatalFailureAsksAPersonAndProceedRunsTheStepAgain() {
        decision().respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).fails(new NonTransientAiException("401 - unauthorized")).respondsWith(RISKS)
                .respondsWith(PLAN).respondsWith(technical());
        WorkId work = work();
        this.runs.start(RunRequest.of(work).at(application()), REQUIREMENTS);
        this.desk.decide(token(work), answer("k1", "approve", ""));

        RunState asked = this.runs.resume(work).state();

        assertThat(asked.status()).isEqualTo(RunStatus.WAITING);
        assertThat(asked.reason()).isEqualTo("awaiting-decision");
        HumanRequest failure = this.desk.requests(work).getLast().request();
        assertThat(failure.reason()).isEqualTo("unauthorized");
        assertThat(failure.outcomes()).containsExactly("proceed", "needs-info", "reject");

        this.desk.decide(newToken(work, failure), answer("k2", "proceed", ""));

        assertThat(this.runs.resume(work).state().status()).isEqualTo(RunStatus.COMPLETED);
    }

    @Test
    void failuresInARowAskAPersonOnceThePacksCountIsReached() {
        decision().respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).fails(new TransientAiException("503 - busy"))
                .fails(new TransientAiException("503 - busy")).respondsWith(PLAN).respondsWith(technical());
        WorkId work = work();
        this.runs.start(RunRequest.of(work).at(application()), REQUIREMENTS);
        this.desk.decide(token(work), answer("k1", "approve", ""));

        RunState asked = this.runs.resume(work).state();

        assertThat(asked.status()).isEqualTo(RunStatus.WAITING);
        HumanRequest tries = this.desk.requests(work).getLast().request();
        assertThat(tries.step()).isEqualTo("design.task-plan#1");
        assertThat(tries.tries()).isEqualTo(2);

        this.desk.decide(newToken(work, tries), answer("k2", "proceed", ""));

        assertThat(this.runs.resume(work).state().status()).isEqualTo(RunStatus.COMPLETED);
    }

    @Test
    void readinessOutOfRoundsAsksAPerson() {
        decision().respondsWith(NEEDS).respondsWith(NEEDS);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);

        RunState asked = this.runs.answer(work, "Some cards.").state();

        assertThat(asked.status()).isEqualTo(RunStatus.WAITING);
        HumanRequest rounds = this.desk.requests(work).getLast().request();
        assertThat(rounds.agent()).isEqualTo("readiness");
        assertThat(rounds.reason()).isEqualTo(PassSteps.CLARIFICATION_ROUNDS);
    }

    @Test
    void aDecisionTheRunCannotBeSavedWithIsNotRecordedAndCanBeSentAgain() {
        decision().respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        WorkId work = work();
        this.runs.start(RunRequest.of(work).at(application()), REQUIREMENTS);
        String token = token(work);
        AgentProcessRepository saving = mock(AgentProcessRepository.class, AdditionalAnswers.delegatesTo(this.processes));
        doThrow(new IllegalStateException("another node saved the run")).when(saving).update(any());
        HumanDesk busy = new HumanDesk(this.platform, saving, this.tokens, this.links, this.requests, this.notifier,
                PassListener.none(), this.locks, this.clock, "http://localhost:8080/human");

        assertThat(busy.decide(token, answer("k1", "approve", ""))).isInstanceOf(HumanDesk.Decided.Busy.class);
        assertThat(this.desk.find(token)).hasValueSatisfying(found -> {
            assertThat(found.status()).isEqualTo(HumanRequestStatus.OPEN);
            assertThat(found.decision()).isEmpty();
        });
        this.clock.advance(Duration.ofSeconds(5));
        assertThat(this.desk.decide(token, answer("k1", "approve", ""))).isInstanceOf(HumanDesk.Decided.Recorded.class);
        assertThat(this.runs.resume(work).state().status()).isEqualTo(RunStatus.COMPLETED);
    }

    @Test
    void timeWaitingForAPersonDoesNotCountTowardsTheDeadline() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT);
        WorkId work = work();
        this.runs.start(RunRequest.of(work), REQUIREMENTS);
        this.clock.advance(Duration.ofMinutes(20));
        this.desk.decide(token(work), answer("k1", "approve", ""));

        this.clock.advance(Duration.ofMinutes(31));
        RunState stopped = this.runs.resume(work).state();

        assertThat(stopped.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(stopped.reason()).isEqualTo("run-deadline");
    }

    private String token(WorkId work) {
        String link = eventually(() -> this.deliveries.link(work));
        return link.substring(link.indexOf('#') + 1);
    }

    /** The token of a newer request on {@code work}, from the link the inbox got for it. */
    private String newToken(WorkId work, HumanRequest request) {
        return eventually(() -> this.deliveries.all().reversed().stream()
                .filter(delivered -> delivered.notice().work().equals(work))
                .filter(delivered -> delivered.notice().request().equals(request.id()))
                .filter(delivered -> !delivered.notice().link().isEmpty())
                .map(delivered -> delivered.notice().link().substring(delivered.notice().link().indexOf('#') + 1))
                .findFirst());
    }

    private static HumanDesk.Submission answer(String key, String outcome, String note) {
        return new HumanDesk.Submission(key, key + outcome + note, outcome, note,
                "{\"outcome\":\"" + outcome + "\",\"comment\":\"" + note + "\"}");
    }

    private static <T> T eventually(Supplier<Optional<T>> probe) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            Optional<T> found = probe.get();
            if (found.isPresent()) {
                return found.get();
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("Nothing turned up within 10s");
    }

    private ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    private ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }

    /** The packs' human rules for these runs, and a clock the tests move. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Rules {

        @Bean
        @Primary
        HumanRulebook reviewRules() {
            Map<AgentId, HumanRules> rules = new LinkedHashMap<>();
            rules.put(AgentId.READINESS, rules(AgentId.READINESS, "notify: [team]\nask: [{ when: failed }]"));
            rules.put(AgentId.DESIGN_COMPONENTS, rules(AgentId.DESIGN_COMPONENTS,
                    "notify: [team]\nmax-reruns: 2\nask: [{ when: always }]"));
            rules.put(AgentId.DESIGN_RISKS, rules(AgentId.DESIGN_RISKS, "notify: [team]\nask: [{ when: failed }]"));
            rules.put(AgentId.DESIGN_TASK_PLAN, rules(AgentId.DESIGN_TASK_PLAN,
                    "notify: [team]\nask: [{ when: { tries: 2 } }]"));
            return HumanRulebook.of(rules);
        }

        @Bean
        @Primary
        MutableClock movableClock() {
            return new MutableClock(Instant.parse("2026-12-01T09:00:00Z"));
        }

        private static HumanRules rules(AgentId agent, String block) {
            return HumanBlock.parse(agent, new Yaml().load(block));
        }
    }
}
