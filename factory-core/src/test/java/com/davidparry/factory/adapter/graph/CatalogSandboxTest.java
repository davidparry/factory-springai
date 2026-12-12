package com.davidparry.factory.adapter.graph;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.observability.MeteredWorkflowObserver;
import com.davidparry.factory.testsupport.JsonFixtures;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogSandboxTest {

    private static final WorkId WORK = new WorkId("1de6bcdb-0467-41ae-83b3-8edde109bb7c");

    @Test
    void aSandboxThatCannotBeCreatedAsksAPersonAndCountsTheGuardrail() throws Exception {
        Path sandbox = Files.createTempFile("sandbox", ".txt");
        Clock clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), java.time.ZoneOffset.UTC);
        InMemoryMemoryStore memory = new InMemoryMemoryStore(clock);
        var codec = JsonFixtures.codec();
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String",
                        "Use https://github.com/davidparry/petstore-factory")));
        AtomicInteger catalogCalls = new AtomicInteger();
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MeteredWorkflowObserver observer = new MeteredWorkflowObserver(registry);
        HumanGate gate = new HumanGate(HumanRulebook.of(Map.of(AgentId.REQUIREMENTS_CATALOG, rules())),
                new SecureRequestTokens(), new HumanLinks(memory, codec), HumanNotifier.none(), clock,
                "https://hitl.example.test/r");
        SessionRepositories sessions = board -> {
            throw new StepFailureException(new StepFailure.Fatal(ReasonCode.SANDBOX_UNAVAILABLE,
                    "The sandbox " + sandbox + " could not be created."));
        };
        StepRunner runner = new StepRunner(error -> error instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName()), RetryPolicy.defaults(), clock,
                pause -> {
                });
        RunDriver driver = new GraphRunDriver(catalog(catalogCalls), memory, codec, runner, RunLimits.defaults(), clock,
                observer, RunMemory.none(), work -> {
                }, new PromptScreen(), RunNotice.none(), RunArchive.none(), new KillSwitch(false), gate,
                com.davidparry.factory.domain.readiness.RequirementsOutcome.none(), sessions);

        RunResult waiting = driver.run(RunRequest.of(WORK));

        assertThat(waiting.status()).isEqualTo(RunStatus.WAITING);
        assertThat(waiting.reason()).isEqualTo("awaiting-decision");
        assertThat(catalogCalls).hasValue(0);
        assertThat(registry.get(AppMeters.GUARDRAIL_VIOLATION)
                .tag("rule", "sandbox-unavailable")
                .tag("step", "requirements.catalog")
                .tag("outcome", "refused")
                .counter()
                .count()).isEqualTo(1);
        assertThat(registry.get(AppMeters.HUMAN_REQUEST).tag("step", "requirements.catalog").counter().count()).isEqualTo(1);
        assertThat(new com.davidparry.factory.domain.run.RunBoard(memory, codec, WORK).humanRequests().getFirst()
                .contentHtml()).contains(sandbox.toString()).contains("could not be created");
    }

    @Test
    void aSandboxFailureThatSaysNothingAsksWithTheReasonCode() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), java.time.ZoneOffset.UTC);
        InMemoryMemoryStore memory = new InMemoryMemoryStore(clock);
        var codec = JsonFixtures.codec();
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String",
                        "Use https://github.com/davidparry/petstore-factory")));
        HumanGate gate = new HumanGate(HumanRulebook.of(Map.of(AgentId.REQUIREMENTS_CATALOG, rules())),
                new SecureRequestTokens(), new HumanLinks(memory, codec), HumanNotifier.none(), clock,
                "https://hitl.example.test/r");
        SessionRepositories sessions = board -> {
            throw new StepFailureException(new StepFailure.Fatal(ReasonCode.SANDBOX_UNAVAILABLE, ""));
        };
        StepRunner runner = new StepRunner(error -> error instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName()), RetryPolicy.defaults(), clock,
                pause -> {
                });
        RunDriver driver = new GraphRunDriver(catalog(new AtomicInteger()), memory, codec, runner,
                RunLimits.defaults(), clock, new MeteredWorkflowObserver(new SimpleMeterRegistry()), RunMemory.none(),
                work -> {
                }, new PromptScreen(), RunNotice.none(), RunArchive.none(), new KillSwitch(false), gate,
                com.davidparry.factory.domain.readiness.RequirementsOutcome.none(), sessions);

        RunResult waiting = driver.run(RunRequest.of(WORK));

        assertThat(waiting.status()).isEqualTo(RunStatus.WAITING);
        assertThat(new com.davidparry.factory.domain.run.RunBoard(memory, codec, WORK).humanRequests().getFirst()
                .contentHtml()).as("with no detail to show, the question carries the code")
                .contains("sandbox-unavailable");
    }

    private static HumanRules rules() {
        HumanPage page = new HumanPage("{{reason}}", values -> values.reason(), AskKind.FAILURE.outcomes(),
                "{\"type\":\"object\"}", "{}");
        return new HumanRules(List.of(new AskRule(1, new AskCondition.Failed(), page, List.of())), List.of(), null,
                HumanRules.DEFAULT_MAX_RERUNS);
    }

    private static AgentCatalog catalog(AtomicInteger catalogCalls) {
        ReadinessVerdict ready = new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "cited");
        return new AgentCatalog() {
            @Override
            public <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType) {
                return new Agent<>() {
                    @Override
                    public AgentId id() {
                        return id;
                    }

                    @Override
                    public Class<I> inputType() {
                        return inputType;
                    }

                    @Override
                    public Class<O> outputType() {
                        return outputType;
                    }

                    @Override
                    public O run(I input, AgentSession session) {
                        if (id.equals(AgentId.REQUIREMENTS_CATALOG)) {
                            catalogCalls.incrementAndGet();
                        }
                        if (id.equals(AgentId.READINESS)) {
                            return outputType.cast(ready);
                        }
                        throw new IllegalStateException(id + " should not run");
                    }
                };
            }

            @Override
            public Set<AgentId> registered() {
                return Set.of(AgentId.ARCHITECTURE_SURVEY, AgentId.READINESS, AgentId.REQUIREMENTS_CATALOG);
            }
        };
    }
}
