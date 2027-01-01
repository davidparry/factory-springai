# CatalogSessions

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogSessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogSessions.java).

## The type

The catalog and technical-design writes a run makes in its checkouts, through each checkout's spec server. A run with no checkout writes nothing.

Public surface:

- `default List<String> write(BoardView board, CatalogDraft draft)`: Writes `draft` into each checkout's catalog through its spec server, under the ask `SessionRepositories.prepare` recorded the person's request as, unless the catalog agent wrote a requirement under that ask itself, and then has the server validate the catalog.
- `default void beginDesign(BoardView board)`: Notes what each checkout's catalog held as an attempt at the technical design begins.
- `default void acceptDesign(BoardView board, String narrative, List<SessionRepositories.TechnicalRequirement> requirements)`: Writes `requirements` into each checkout's `requirements/technical.json` through its spec server, under the ask the catalog step recorded, unless the design agent wrote one there itself, then validates the catalog and writes `narrative` into `design/technical-design.md`, headed by the requirements' ids.
- `default Optional<String> unconfirmed(BoardView board)`: What a person reads to confirm the catalog before design: each ask the catalog step recorded on `board` that no person has confirmed yet, with every requirement under it.
- `default Optional<String> confirm(BoardView board)`: Records a person's approval of the asks `unconfirmed` shows: the spec server marks each requirement under them accepted by `user` and each ask confirmed.
- `default void reviseRequirement(BoardView board, RequirementRevision revision)`: Rewords one of this run's requirements with criteria supplied by a person, reopening its confirmation.
- `default List<String> criteria(BoardView board)`: Acceptance-criterion lines of the requirements the catalog step added or reworded, read from each checkout's catalog and the files it includes.
- `default List<SpecDocument.Entry> existing(BoardView board)`: The requirements each checkout's catalog held when the catalog step began: what a duplicate or a conflict may name.
- `default void remember(BoardView board)`: Pins the catalog's content hash, over the root and every file it includes, with the branch, version and commit.
- `default String release()`: The name and version the spec server that wrote the catalog gave, such as `factory-spec-mcp 0.0.26`; blank before a server started.

Implemented by [SessionRepositories](SessionRepositories.md).

## Training

1. What is `CatalogSessions` responsible for?
2. Which methods does `CatalogSessions` expose?
3. Which classes implement `CatalogSessions`?

### Answers

1. The catalog and technical-design writes a run makes in its checkouts, through each checkout's spec server.
2. `write`, `beginDesign`, `acceptDesign`, `unconfirmed`, `confirm`, `reviseRequirement`, `criteria`, `existing`, `remember`, `release`.
3. `SessionRepositories`.
