package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.ProjectSessions;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

/**
 * Checks the repositories named on a board out under that work's session folder. {@link #open}
 * does that before the architecture survey. {@link #prepare} does it again before the catalog
 * agent, and also refuses when the spec file no longer matches the recorded one. Empty when there
 * is nothing to check out or every checkout succeeded. A value is the clarification to ask. The
 * testing steps work in the same checkouts, through {@link ProjectSessions}.
 */
public interface SessionRepositories extends ProjectCatalog, ProjectSessions {

    Optional<String> prepare(BoardView board);

    /**
     * Checks the work's repositories out without comparing the spec catalog. Empty when there is
     * nothing to check out or every checkout succeeded.
     */
    default Optional<String> open(BoardView board) {
        return Optional.empty();
    }

    /**
     * The stored architecture picture when every checkout's source fingerprint still matches.
     * Empty when nothing is checked out, or any repository changed.
     */
    default Optional<ArchitectureBrief> surveyed(BoardView board) {
        return Optional.empty();
    }

    /**
     * The area index the survey model reads. Empty when nothing is checked out.
     */
    default Optional<String> surveyInput(BoardView board) {
        return Optional.empty();
    }

    /** Pins {@code narrative} and returns the picture later steps are shown. */
    default ArchitectureBrief acceptSurvey(BoardView board, String narrative) {
        return new ArchitectureBrief(narrative);
    }

    /** The projects mapped to the work's client id; none without a client server. */
    @Override
    default List<RepositoryUrls.Found> projects(BoardView board) {
        return List.of();
    }

    /**
     * Writes {@code draft} into each checkout's catalog through its spec server, under the ask
     * {@link #prepare} recorded the person's request as, unless the catalog agent wrote a requirement
     * under that ask itself, and then has the server validate the catalog. Each criterion becomes one
     * business requirement, except that criteria telling the same story become one together; each is
     * accepted {@code automatic} when the server's review passes it. A call the
     * server refuses, or a catalog that does not validate, takes back everything the attempt wrote and
     * fails the attempt. An ask nothing was written under is taken back as well. Returns the asks
     * that hold requirements now, one line per checkout: its repository, then the ask's id.
     */
    default List<String> write(BoardView board, CatalogDraft draft) {
        return List.of();
    }

    /** Notes what each checkout's catalog holds as an attempt at the technical design begins. */
    default void beginDesign(BoardView board) {
    }

    /**
     * Writes {@code requirements} into each checkout's {@code requirements/technical.json} through
     * its spec server, under the ask the catalog step recorded, unless the design agent wrote one
     * there itself, then validates the catalog and writes {@code narrative} into
     * {@code design/technical-design.md}, headed by the requirements' ids. A refusal, or a catalog
     * that does not validate, takes back what the attempt wrote and fails the attempt.
     */
    default void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements) {
    }

    /**
     * What a person reads to confirm the catalog before design: each ask the catalog step recorded
     * on {@code board} that no person has confirmed yet, with every requirement under it. Empty when
     * every one is confirmed, or the step recorded none.
     */
    default Optional<String> unconfirmed(BoardView board) {
        return Optional.empty();
    }

    /**
     * Records a person's approval of the asks {@link #unconfirmed} shows: the spec server marks each
     * requirement under them accepted by {@code user} and each ask confirmed. Returns why an ask is
     * still not ready, in the server's words, or empty when every one is.
     */
    default Optional<String> confirm(BoardView board) {
        return Optional.empty();
    }

    /** Rewords one of this run's requirements with criteria supplied by a person, reopening its confirmation. */
    default void reviseRequirement(BoardView board, RequirementRevision revision) {
        throw new UnsupportedOperationException("No spec server can revise the requirement");
    }

    /** Applies a production draft in the active journal and returns the observed changes and snapshot. */
    default DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft) {
        throw new UnsupportedOperationException("no checkout applies delivery");
    }

    /** Runs the unit's full verification build, not only its unit-test task. */
    default TestRun verifyDelivery(BoardView board, ProjectFacts.Target target) {
        return TestRun.unverified(target.repository(), target.unit().id(), TestRun.BUILD,
                List.of("no spec server verifies delivery"));
    }

    /** Marks the supplied requirements implemented through their servers in the active journal. */
    default void markDelivered(BoardView board, List<SpecRequirement> requirements) {
        throw new UnsupportedOperationException("no checkout marks requirements delivered");
    }

    /**
     * Acceptance-criterion lines of the requirements the catalog step added or reworded, read from
     * each checkout's catalog and the files it includes. Empty when it wrote none.
     */
    default List<String> criteria(BoardView board) {
        return List.of();
    }

    /**
     * The requirements each checkout's catalog held when the catalog step began: what a duplicate or
     * a conflict may name. Empty when nothing is checked out.
     */
    default List<SpecDocument.Entry> existing(BoardView board) {
        return List.of();
    }

    /**
     * Pins the catalog's content hash, over the root and every file it includes, with the branch,
     * version and commit. Does nothing when no file was written.
     */
    default void remember(BoardView board) {
    }

    /**
     * The name and version the spec server that wrote the catalog gave, such as
     * {@code factory-spec-mcp 0.0.26}; blank before a server started.
     */
    default String release() {
        return "";
    }

    /** No git server is configured, so a pass does not check a repository out. */
    SessionRepositories NONE = board -> Optional.empty();

    /** One technical requirement of the design, as the spec server is asked to write it. */
    record TechnicalRequirement(String title, String story, String given, String when, String then) {

        /**
         * Its one acceptance criterion, phrased Given, When, Then as the spec server requires. A part
         * that already opens with its keyword is not given a second one.
         */
        public String criterion() {
            return "Given " + bare(this.given, "given") + ", when " + bare(this.when, "when") + ", then "
                    + bare(this.then, "then");
        }

        private static String bare(String part, String keyword) {
            String text = part.strip();
            return text.regionMatches(true, 0, keyword + " ", 0, keyword.length() + 1)
                    ? text.substring(keyword.length() + 1).strip() : text;
        }
    }
}
