package com.davidparry.factory.config;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import com.davidparry.factory.adapter.agent.PackAgentFactory;
import com.davidparry.factory.adapter.assurance.Assurance;
import com.davidparry.factory.adapter.assurance.AssuranceBoard;
import com.davidparry.factory.adapter.assurance.AssuranceListener;
import com.davidparry.factory.adapter.assurance.Lessons;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.SecurityReviewPolicy;
import com.davidparry.factory.domain.assurance.SecurityScanner;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.JsonFixtures;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentCaptor;

/** Assurance marks a run only while it is on, and its counters follow the listener. */
class AssuranceConfigTest {

    private final AssuranceConfig config = new AssuranceConfig();

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    @Test
    void assuranceOffLeavesANewRunUnmarkedAndReviewsNothing() {
        Assurance assurance = this.config.assurance(mock(AgentCatalog.class), JsonFixtures.codec(), new PromptScreen(),
                lessons(), AssuranceListener.NONE, mock(SecurityScanner.class), List::of,
                new SecurityReviewProperties(true), false);
        RunBoard board = new RunBoard(this.memory, JsonFixtures.codec(), new WorkId("REQ-7"));

        assurance.begin(board);

        assertThat(assurance).isSameAs(Assurance.NONE);
        assertThat(AssuranceBoard.assured(board.view())).isFalse();
        assertThatThrownBy(() -> assurance.standalone("https://github.com/acme/shop"))
                .isInstanceOf(IllegalStateException.class).hasMessage("Assurance is off");
    }

    @Test
    void assuranceOnMarksANewRun() {
        Assurance assurance = this.config.assurance(mock(AgentCatalog.class), JsonFixtures.codec(), new PromptScreen(),
                lessons(), AssuranceListener.NONE, mock(SecurityScanner.class), List::of,
                new SecurityReviewProperties(true), true);
        RunBoard board = new RunBoard(this.memory, JsonFixtures.codec(), new WorkId("REQ-7"));

        assurance.begin(board);

        assertThat(assurance).isNotSameAs(Assurance.NONE);
        assertThat(AssuranceBoard.assured(board.view())).isTrue();
        assertThat(assurance.autoApprove()).isTrue();
        assertThat(board.view().latest(AssuranceBoard.SLICE, SecurityReviewPolicy.class))
                .contains(new SecurityReviewPolicy(true));
    }

    @Test
    void autoApproveIsOnOnlyWhenSpringAndThePackBothAllowIt() {
        AgentPack off = new AgentPack(com.davidparry.factory.domain.agent.AgentId.SECURITY_REVIEW,
                com.davidparry.factory.domain.agent.ModelRole.REVIEW, "Review.", List.of(), List.of(), List.of(),
                List.of(), null, null, null, null, null, null, null, null, List.of(), false);
        Assurance springOff = this.config.assurance(mock(AgentCatalog.class), JsonFixtures.codec(), new PromptScreen(),
                lessons(), AssuranceListener.NONE, mock(SecurityScanner.class), List::of,
                new SecurityReviewProperties(false), true);
        Assurance packOff = this.config.assurance(mock(AgentCatalog.class), JsonFixtures.codec(), new PromptScreen(),
                lessons(), AssuranceListener.NONE, mock(SecurityScanner.class), () -> List.of(off),
                new SecurityReviewProperties(true), true);
        Assurance omitted = this.config.assurance(mock(AgentCatalog.class), JsonFixtures.codec(), new PromptScreen(),
                lessons(), AssuranceListener.NONE, mock(SecurityScanner.class), List::of,
                new SecurityReviewProperties(null), true);

        assertThat(springOff.autoApprove()).isFalse();
        assertThat(packOff.autoApprove()).isFalse();
        assertThat(omitted.autoApprove()).isTrue();
        assertThat(new SecurityReviewProperties(null).on()).isTrue();
    }

    @Test
    void theJudgeGateIsInstalledOnlyWhileAssuranceIsOn() {
        PackAgentFactory factory = mock(PackAgentFactory.class);
        this.config.assuranceGate(factory, null, null, null, this.memory, JsonFixtures.codec(), new PromptScreen(),
                lessons(), AssuranceListener.NONE, false, 2, 40000).afterSingletonsInstantiated();
        verify(factory, never()).gate(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void withoutAMeterRegistryTheListenerRecordsNothing() {
        @SuppressWarnings("unchecked")
        ObjectProvider<io.micrometer.core.instrument.MeterRegistry> meters = mock(ObjectProvider.class);
        when(meters.getIfAvailable()).thenReturn(null);

        assertThat(this.config.assuranceListener(meters)).isSameAs(AssuranceListener.NONE);
    }

    @Test
    void theListenerCountsEachJudgmentReviewAndViolation() {
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        @SuppressWarnings("unchecked")
        ObjectProvider<io.micrometer.core.instrument.MeterRegistry> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(meters);
        AssuranceListener listener = this.config.assuranceListener(provider);
        Assessment assessment = new Assessment(List.of(new Assessment.Score("fits", 80, "seen")), 70, 0.9, List.of(),
                List.of());

        listener.judged(Judged.of("architecture.survey#1", "architecture.survey", "quality.judge", 12, assessment));
        listener.unjudged("architecture.survey", "judge-unavailable");
        listener.reviewed(SecurityReport.of(SecurityReport.DESIGN,
                new SecurityReview("clear", 0.9, List.of(), List.of(), List.of())));
        listener.reviewed(SecurityReport.of(SecurityReport.CODE, new SecurityReview("exposed", 0.8, List.of(
                new com.davidparry.factory.domain.assurance.SecurityFinding("data", "critical", "logged", "card",
                        "drop it", "")), List.of(), List.of())));
        listener.violated(new Violation(Violation.PRECONDITION, "high", "readiness", "survey has not succeeded"));

        assertThat(meters.counter(AppMeters.JUDGED, "step", "architecture.survey", "outcome", "accepted").count())
                .isEqualTo(1);
        assertThat(meters.counter(AppMeters.UNJUDGED, "step", "architecture.survey", "outcome", "judge-unavailable")
                .count()).isEqualTo(1);
        assertThat(meters.counter(AppMeters.SECURITY_REVIEW, "step", "design", "outcome", "clear").count()).isEqualTo(1);
        assertThat(meters.counter(AppMeters.SECURITY_REVIEW, "step", "code", "outcome", "blocked").count()).isEqualTo(1);
        assertThat(meters.counter(AppMeters.VIOLATION, "step", "precondition", "outcome", "high").count()).isEqualTo(1);
    }

    @Test
    void findingsAreOfferedFromTheBoardTheStoreKeeps() {
        FindingStore store = this.config.findingStore(this.memory, JsonFixtures.codec());
        assertThat(this.config.lessons(store)).isNotNull();
        assertThat(this.config.findingCandidates(store, new PromptScreen())).isNotNull();
        assertThat(store.memory()).isSameAs(this.memory);
        com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader loader = mock(
                com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader.class);
        when(loader.load()).thenReturn(List.of());
        assertThat(this.config.classpathAgentPacks(loader).load()).isEmpty();
        RunBoard scoped = new RunBoard(this.memory, JsonFixtures.codec(), new WorkId("REQ-7"));
        scoped.recordSuccess(com.davidparry.factory.domain.agent.AttemptContext.first(
                com.davidparry.factory.domain.agent.StepKey.of(
                        com.davidparry.factory.domain.agent.AgentId.ARCHITECTURE_SURVEY, 1)),
                com.davidparry.factory.domain.agent.AgentId.ARCHITECTURE_SURVEY, "shop");
        store.report(com.davidparry.factory.domain.improvement.Finding.open(
                com.davidparry.factory.domain.improvement.Finding.Category.FRAMEWORK, "REQ-7", "design.components",
                "thin draft", "quality.judge", "REQ-7", "seen",
                com.davidparry.factory.domain.assurance.Severity.MEDIUM, "retry", "score again", "score at least 70"));
        assertThat(this.config.findingCandidates(store, new PromptScreen()).offer(
                new com.davidparry.factory.domain.agent.MemoryQuery(
                        com.davidparry.factory.domain.agent.AgentSpec.of(
                                com.davidparry.factory.domain.agent.AgentId.DESIGN_COMPONENTS, String.class,
                                String.class)
                                .modelRole(com.davidparry.factory.domain.agent.ModelRole.DESIGN).systemPrompt("Design.")
                                .userMessage(input -> input).build(),
                        "task", new WorkId("REQ-7"), 0, List.of(),
                        new com.davidparry.factory.domain.memory.SessionView(this.memory, JsonFixtures.codec()),
                        String::length)).candidates()).isNotEmpty();
    }

    @Test
    void theJudgeGateIsInstalledWhileAssuranceIsOn() {
        PackAgentFactory factory = mock(PackAgentFactory.class);
        AgentCatalog catalog = mock(AgentCatalog.class);
        this.config.assuranceGate(factory, new org.springframework.core.io.support.PathMatchingResourcePatternResolver(),
                tools.jackson.databind.json.JsonMapper.builder().build(), catalog, this.memory,
                JsonFixtures.codec(), new PromptScreen(), lessons(), AssuranceListener.NONE, true, 2, 40000)
                .afterSingletonsInstantiated();
        ArgumentCaptor<com.davidparry.factory.adapter.agent.OutputGate> gate = ArgumentCaptor
                .forClass(com.davidparry.factory.adapter.agent.OutputGate.class);
        verify(factory).gate(gate.capture());
        when(catalog.require(com.davidparry.factory.domain.agent.AgentId.QUALITY_JUDGE,
                com.davidparry.factory.domain.assurance.JudgeBrief.class, Assessment.class))
                .thenReturn(new com.davidparry.factory.domain.agent.Agent<>() {
                    @Override
                    public com.davidparry.factory.domain.agent.AgentId id() {
                        return com.davidparry.factory.domain.agent.AgentId.QUALITY_JUDGE;
                    }

                    @Override
                    public Class<com.davidparry.factory.domain.assurance.JudgeBrief> inputType() {
                        return com.davidparry.factory.domain.assurance.JudgeBrief.class;
                    }

                    @Override
                    public Class<Assessment> outputType() {
                        return Assessment.class;
                    }

                    @Override
                    public Assessment run(com.davidparry.factory.domain.assurance.JudgeBrief input,
                            com.davidparry.factory.domain.agent.AgentSession session) {
                        return new Assessment(List.of(new Assessment.Score("fits", 90, "seen")), 70, 0.9, List.of(),
                                List.of());
                    }
                });
        RunBoard board = new RunBoard(this.memory, JsonFixtures.codec(), new WorkId("REQ-7"));
        com.davidparry.factory.adapter.assurance.AssuranceBoard.record(board, JsonFixtures.codec(),
                com.davidparry.factory.domain.assurance.Assured.CURRENT);
        AgentSpec<String, String> survey = AgentSpec
                .of(com.davidparry.factory.domain.agent.AgentId.ARCHITECTURE_SURVEY, String.class, String.class)
                .modelRole(com.davidparry.factory.domain.agent.ModelRole.REVIEW).systemPrompt("survey")
                .userMessage(text -> text).build();
        assertThat(gate.getValue().pass(survey, "survey",
                new com.davidparry.factory.domain.agent.AgentSession(new WorkId("REQ-7"),
                        com.davidparry.factory.domain.agent.RunBudget.unlimited(),
                        com.davidparry.factory.domain.agent.AttemptContext.first(
                                com.davidparry.factory.domain.agent.StepKey.of(
                                        com.davidparry.factory.domain.agent.AgentId.ARCHITECTURE_SURVEY, 1)),
                        List.of()),
                "the picture", note -> "again").output()).isEqualTo("the picture");
    }

    @Test
    void aRejectedJudgmentIsCounted() {
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        @SuppressWarnings("unchecked")
        ObjectProvider<io.micrometer.core.instrument.MeterRegistry> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(meters);
        Assessment assessment = new Assessment(List.of(new Assessment.Score("fits", 40, "seen")), 70, 0.9, List.of(),
                List.of());

        this.config.assuranceListener(provider).judged(Judged.of("architecture.survey#1", "architecture.survey",
                "quality.judge", 12, assessment));

        assertThat(meters.counter(AppMeters.JUDGED, "step", "architecture.survey", "outcome", "rejected").count())
                .isEqualTo(1);
    }

    private Lessons lessons() {
        return new Lessons(new FindingStore(this.memory, JsonFixtures.codec()));
    }
}
