package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.memory.BoardView;

/**
 * Checks the repositories named on a board out under that work's session folder. {@link #open}
 * does that before the architecture survey. {@link #prepare} does it again before the catalog
 * agent, and also refuses when the spec file no longer matches the recorded one. Empty when there
 * is nothing to check out or every checkout succeeded. A value is the clarification to ask.
 */
public interface SessionRepositories extends ProjectCatalog {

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
     * Writes {@code draft} into each checkout's {@code requirements/requirements.json} when the
     * catalog tools wrote no requirement there. The person's request stays the ask. Each criterion
     * becomes one business requirement.
     */
    default void capture(BoardView board, CatalogDraft draft) {
    }

    /**
     * Adds {@code additions} to each checkout's requirements document and writes {@code narrative}
     * into {@code design/technical-design.md}, headed by the requirement ids just added.
     */
    default void acceptDesign(BoardView board, String narrative, List<SpecDocument.Addition> additions) {
    }

    /** Acceptance-criterion lines read from a checkout's catalog file. Empty when none was written. */
    default List<String> criteria(BoardView board) {
        return List.of();
    }

    /** Pins the catalog file's content hash, branch, version and commit. Does nothing when no file was written. */
    default void remember(BoardView board) {
    }

    /** No git server is configured, so a pass does not check a repository out. */
    SessionRepositories NONE = board -> Optional.empty();
}
