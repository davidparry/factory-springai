package com.davidparry.factory.adapter.graph;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/** Preconditions, transitions, postconditions, tool results and checkout side effects. */
class NodeCheckTest {

    private static final WorkId WORK = new WorkId("REQ-9");

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(), WORK);

    @Test
    void readinessBeforeTheSurveyIsAPrecondition() {
        assertThat(NodeCheck.before(this.board, AgentId.READINESS))
                .extracting(Violation::kind, Violation::detail)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(Violation.PRECONDITION,
                        "architecture.survey has not succeeded"));
    }

    @Test
    void aMoveTheRouteDoesNotAllowIsATransition() {
        succeed(AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("surveyed"));
        succeed(AgentId.DEVELOPMENT_IMPLEMENT, new DevelopmentDraft(List.of(), null, null));

        assertThat(NodeCheck.before(this.board, AgentId.READINESS)).extracting(Violation::kind)
                .contains(Violation.TRANSITION);
    }

    @Test
    void aFinishedStepWithNoAttemptIsAPostcondition() {
        assertThat(NodeCheck.after(this.board, AgentId.READINESS, StepKey.of(AgentId.READINESS, 1), null, null))
                .extracting(Violation::kind)
                .containsExactly(Violation.POSTCONDITION);
    }

    @Test
    void aFailedAttemptIsNotAPostcondition() {
        AttemptContext attempt = AttemptContext.first(StepKey.of(AgentId.READINESS, 1));
        this.board.recordFailure(attempt, AgentId.READINESS,
                new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "no"));

        assertThat(NodeCheck.after(this.board, AgentId.READINESS, attempt.step(), attempt.report(), null)).isEmpty();
    }

    @Test
    void anEmptyToolResultIsRecorded() {
        AttemptContext attempt = succeed(AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("surveyed"));
        attempt.report().toolCall("boardLast", "{}", "");

        assertThat(NodeCheck.after(this.board, AgentId.ARCHITECTURE_SURVEY, attempt.step(), attempt.report(), null))
                .extracting(Violation::kind)
                .containsExactly(Violation.TOOL_RESULT);
    }

    @Test
    void aWithheldToolResultIsDoubtful() {
        assertThat(NodeCheck.doubtful("lookup {} -> the screen withheld")).isTrue();
        assertThat(NodeCheck.doubtful("lookup {} -> null")).isTrue();
        assertThat(NodeCheck.doubtful("lookup without a result")).isTrue();
        assertThat(NodeCheck.doubtful("lookup {} -> found")).isFalse();
    }

    @Test
    void aCatalogSuccessWithoutACatalogFileIsASideEffect(@TempDir Path sandbox) throws Exception {
        Path checkout = sandbox.resolve(WORK.value()).resolve("petstore");
        Files.createDirectories(checkout);
        succeed(AgentId.REQUIREMENTS_CATALOG, new ReadinessVerdict(ReadinessStatus.READY, 1, List.of(), List.of(), "ok"));

        assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1), new AttemptReport(), sandbox))
                .extracting(Violation::kind)
                .contains(Violation.SIDE_EFFECT);
    }

    @Test
    void aCatalogSuccessThatWroteTheCatalogHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Path catalog = sandbox.resolve(WORK.value()).resolve("petstore").resolve("requirements");
        Files.createDirectories(catalog);
        Files.writeString(catalog.resolve("requirements.json"), "{}");
        succeed(AgentId.REQUIREMENTS_CATALOG, new ReadinessVerdict(ReadinessStatus.READY, 1, List.of(), List.of(), "ok"));

        assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1), new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void aTechnicalDesignWithoutItsFileIsASideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.DESIGN_TECHNICAL, "designed");

        assertThat(NodeCheck.after(this.board, AgentId.DESIGN_TECHNICAL, StepKey.of(AgentId.DESIGN_TECHNICAL, 1),
                new AttemptReport(), sandbox)).extracting(Violation::kind).contains(Violation.SIDE_EFFECT);
    }

    @Test
    void implementationWithNoOutputIsASideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.DEVELOPMENT_IMPLEMENT, new DevelopmentDraft(List.of(), null, null));

        assertThat(NodeCheck.after(this.board, AgentId.DEVELOPMENT_IMPLEMENT,
                StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1), new AttemptReport(), sandbox))
                .extracting(Violation::kind)
                .contains(Violation.SIDE_EFFECT);
    }

    @Test
    void aTechnicalDesignThatWroteItsFileHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Path design = sandbox.resolve(WORK.value()).resolve("petstore").resolve("design");
        Files.createDirectories(design);
        Files.writeString(design.resolve("technical-design.md"), "# Technical design\n");
        succeed(AgentId.DESIGN_TECHNICAL, "designed");

        assertThat(NodeCheck.after(this.board, AgentId.DESIGN_TECHNICAL, StepKey.of(AgentId.DESIGN_TECHNICAL, 1),
                new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void aBlockedImplementationHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.DEVELOPMENT_IMPLEMENT, new DevelopmentDraft(List.of(),
                new DevelopmentDraft.Blocker(DevelopmentDraft.Target.TEST, "petstore", "T-1", "blocked"), null));

        assertThat(NodeCheck.after(this.board, AgentId.DEVELOPMENT_IMPLEMENT,
                StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1), new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void anImplementationThatLeftEvidenceHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.DEVELOPMENT_IMPLEMENT, new DevelopmentDraft(List.of(), null,
                new DeliveryEvidence("abc", List.of(new DeliveryEvidence.Change("petstore", "app", "src/A.java",
                        "a", "b", List.of("R-1"))))));

        assertThat(NodeCheck.after(this.board, AgentId.DEVELOPMENT_IMPLEMENT,
                StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1), new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void aSandboxWithNoCheckoutHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()));
        succeed(AgentId.REQUIREMENTS_CATALOG, "catalog");

        assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1), new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void implementationWhoseOutputIsNotADraftIsASideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.DEVELOPMENT_IMPLEMENT, "done");

        assertThat(NodeCheck.after(this.board, AgentId.DEVELOPMENT_IMPLEMENT,
                StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1), new AttemptReport(), sandbox))
                .extracting(Violation::kind)
                .contains(Violation.SIDE_EFFECT);
    }

    @Test
    void aSuccessAPersonSentBackIsAPostcondition() {
        AttemptContext attempt = succeed(AgentId.READINESS, new ReadinessVerdict(ReadinessStatus.READY, 1, List.of(),
                List.of(), "ok"));
        DeliveryFixtures.rerun(this.board, attempt.step(),
                com.davidparry.factory.domain.agent.HumanOutcome.NEEDS_INFO, "again");

        assertThat(NodeCheck.after(this.board, AgentId.READINESS, attempt.step(), attempt.report(), null))
                .extracting(Violation::kind)
                .contains(Violation.POSTCONDITION);
    }

    @Test
    void aNullSandboxOrAStepThatDidNotJustSucceedHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("surveyed"));

        assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1), new AttemptReport(), null)).isEmpty();
        assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1), new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void implementationWithEmptyEvidenceIsASideEffect(@TempDir Path sandbox) throws Exception {
        Files.createDirectories(sandbox.resolve(WORK.value()).resolve("petstore"));
        succeed(AgentId.DEVELOPMENT_IMPLEMENT, new DevelopmentDraft(List.of(), null,
                new DeliveryEvidence("abc", List.of())));

        assertThat(NodeCheck.after(this.board, AgentId.DEVELOPMENT_IMPLEMENT,
                StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1), new AttemptReport(), sandbox))
                .extracting(Violation::kind)
                .contains(Violation.SIDE_EFFECT);
    }

    @Test
    void aHiddenFolderAndAFileAreNotCheckouts(@TempDir Path sandbox) throws Exception {
        Path work = sandbox.resolve(WORK.value());
        Files.createDirectories(work.resolve(".hidden"));
        Files.writeString(work.resolve("notes.txt"), "not a checkout");
        succeed(AgentId.REQUIREMENTS_CATALOG, "catalog");

        assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1), new AttemptReport(), sandbox)).isEmpty();
    }

    @Test
    void anUnreadableWorkFolderHasNoSideEffect(@TempDir Path sandbox) throws Exception {
        Path work = sandbox.resolve(WORK.value());
        Files.createDirectories(work.resolve("petstore"));
        succeed(AgentId.REQUIREMENTS_CATALOG, "catalog");
        Files.setPosixFilePermissions(work, java.util.Set.of());
        try {
            assertThat(NodeCheck.after(this.board, AgentId.REQUIREMENTS_CATALOG,
                    StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1), new AttemptReport(), sandbox)).isEmpty();
        }
        finally {
            Files.setPosixFilePermissions(work, java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
        }
    }

    private AttemptContext succeed(AgentId agent, Object output) {
        AttemptContext attempt = AttemptContext.first(StepKey.of(agent, 1));
        this.board.recordSuccess(attempt, agent, output);
        return attempt;
    }
}
