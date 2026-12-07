# SessionIndex

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/SessionIndex.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/SessionIndex.java).

## The type

The requirements sessions on this server. `MemoryStore` cannot list works, so the directory is a board of its own, `WORK`: one `MemoryId.SESSIONS` entry per work, the work id and the poster's client id when one was bound. A server session id names one session. A client id names every session bound to it, so a reused name returns more than one. Each write passes the head it read and is tried again on a `MemoryConflictException`.

Public surface:

- `WorkId WORK = new WorkId("factory-sessions")`: The work the directory is kept on.
- `SessionIndex(MemoryStore memory)`
- `static boolean reserved(WorkId work)`: Whether `work` is the directory rather than a run.
- `List<SessionRef> list()`: Every session, oldest first.
- `Optional<SessionRef> find(String id)`: The one session `id` names.
- `List<SessionRef> matching(String id)`: Every session `id` names.
- `void record(WorkId work)`: Records `work` with no client id.
- `void bind(String clientId, WorkId work)`: Binds `clientId` to `work`, recording the work when it was not.

Nested record `SessionIndex.SessionRef`: One requirements session.

- `SessionRef(String serverSessionId, String clientId)`

## Training

1. What is `SessionIndex` responsible for?
2. Which methods does `SessionIndex` expose?
3. What does the test `aWorkIsRecordedOnceAndOpensByItsServerSessionId` cover?

### Answers

1. The requirements sessions on this server.
2. `reserved`, `list`, `find`, `matching`, `record`, `bind`.
3. `aWorkIsRecordedOnceAndOpensByItsServerSessionId` in [factory-core/src/test/java/com/davidparry/factory/domain/run/SessionIndexTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/SessionIndexTest.java) is the first test of `SessionIndex`. It exercises the behavior named by that method: a work is recorded once and opens by its server session id. Other tests in that file: `aClientIdBindsToTheWorkAndEitherIdFindsIt`, `aClientIdMayBeTheWorkIdItNames`, `aCrossBindingIsRefusedAndWritesNothingNew`, `aReusedClientIdNamesEverySessionAndTheServerSessionIdNamesOne`, `aServerSessionIdWinsWhenAClientIdRepeatsIt`, `aWriteThatMeetsAnotherIsTriedAgainAtTheNewHead`, `aBindThatMeetsAnotherHidesAtTheNewHead`, `anIndexThatKeepsMovingIsGivenUpOn`.
