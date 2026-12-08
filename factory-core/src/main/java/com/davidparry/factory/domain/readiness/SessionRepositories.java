package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.memory.BoardView;

/**
 * Checks the repositories named on a board out under that work's session folder, before the
 * catalog agent runs. Empty when there is nothing to check out or every checkout succeeded. A
 * value is the clarification to ask because a repository could not be read, or the catalog file
 * no longer matches the recorded one.
 */
public interface SessionRepositories extends ProjectCatalog {

    Optional<String> prepare(BoardView board);

    /** The projects mapped to the work's client id; none without a client server. */
    @Override
    default List<RepositoryUrls.Found> projects(BoardView board) {
        return List.of();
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
