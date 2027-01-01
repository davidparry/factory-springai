package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.testing.ProjectSessions;

/**
 * Checks the repositories named on a board out under that work's session folder. {@link #open}
 * does that before the architecture survey. {@link #prepare} does it again before the catalog
 * agent, and also refuses when the spec file no longer matches the recorded one. Empty when there
 * is nothing to check out or every checkout succeeded. A value is the clarification to ask. The
 * catalog writes go through {@link CatalogSessions}, the testing steps through {@link ProjectSessions},
 * and delivery through {@link DeliverySessions}.
 */
public interface SessionRepositories extends ProjectCatalog, CatalogSessions, ProjectSessions, DeliverySessions {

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

    /** The deterministic security evidence of every checkout; none when nothing is checked out. */
    default SecurityEvidence securityEvidence(BoardView board) {
        return SecurityEvidence.NONE;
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

    /** No git server is configured, so a pass does not check a repository out. */
    SessionRepositories NONE = board -> Optional.empty();

    /** One technical requirement of the design, as the spec server is asked to write it. */
    record TechnicalRequirement(String title, String story, String given, String when, String then) {

        /**
         * Its one acceptance criterion, phrased Given, When, Then as the spec server requires. A part
         * that already opens with its keyword is not given a second one.
         */
        public String criterion() {
            return TechnicalDesign.criterion(this.given, this.when, this.then);
        }
    }
}
