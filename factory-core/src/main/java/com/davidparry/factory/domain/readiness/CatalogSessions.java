package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.BoardView;

/**
 * The catalog and technical-design writes a run makes in its checkouts, through each checkout's
 * spec server. A run with no checkout writes nothing.
 */
public interface CatalogSessions {

    /**
     * Writes {@code draft} into each checkout's catalog through its spec server, under the ask
     * {@link SessionRepositories#prepare} recorded the person's request as, unless the catalog agent
     * wrote a requirement under that ask itself, and then has the server validate the catalog. Each
     * criterion becomes one business requirement, except that criteria telling the same story become
     * one together; each is accepted {@code automatic} when the server's review passes it. A call the
     * server refuses, or a catalog that does not validate, takes back everything the attempt wrote and
     * fails the attempt. An ask nothing was written under is taken back as well. Returns the asks
     * that hold requirements now, one line per checkout: its repository, then the ask's id.
     */
    default List<String> write(BoardView board, CatalogDraft draft) {
        return List.of();
    }

    /** Notes what each checkout's catalog held as an attempt at the technical design begins. */
    default void beginDesign(BoardView board) {
    }

    /**
     * Writes {@code requirements} into each checkout's {@code requirements/technical.json} through
     * its spec server, under the ask the catalog step recorded, unless the design agent wrote one
     * there itself, then validates the catalog and writes {@code narrative} into
     * {@code design/technical-design.md}, headed by the requirements' ids. A refusal, or a catalog
     * that does not validate, takes back what the attempt wrote and fails the attempt.
     */
    default void acceptDesign(BoardView board, String narrative,
            List<SessionRepositories.TechnicalRequirement> requirements) {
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
}
