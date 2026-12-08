package com.davidparry.factory.domain.readiness;

import java.util.List;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;

/**
 * The project URLs mapped to the client id of a board's work. Empty when the work has no client
 * id, or the client server returns no project URL.
 */
@FunctionalInterface
public interface ProjectCatalog {

    List<Found> projects(BoardView board);
}
