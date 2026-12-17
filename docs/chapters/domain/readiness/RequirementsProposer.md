# RequirementsProposer

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsProposer.java).

## The type

A READY verdict's requirements become a pinned SEMANTIC proposition with the authority of an `Authority.ACCEPTED_REQUIREMENT`: they are a fact about the application, and they do not fade the way the verdict's episodic note does. The subject is the work, so a later acceptance of the same work supersedes it. The text is the requirements document the next stage reads.

Public surface:

- `ContextId APPLICATION = new ContextId("application")`: The context that holds the application's requirements, whichever run accepted them.
- `RequirementsProposer(String project)`
- `List<Proposition> propose(BoardView board, ContextId context, Instant now)`
- `static Proposition application(WorkId work, RequirementsCatalog catalog, long sequence, Instant now)`: The whole file, one proposition, so the application remembers every accepted entry.
- `static Proposition work(WorkId work, ContextId context, RequirementsCatalog.Accepted accepted, Instant now)`: This work's accepted entries.

## Training

1. What is `RequirementsProposer` responsible for?
2. Which methods does `RequirementsProposer` expose?
3. What does the test `aReadyVerdictIsAPinnedFact` cover?

### Answers

1. A READY verdict's requirements become a pinned SEMANTIC proposition with the authority of an `Authority.ACCEPTED_REQUIREMENT`: they are a fact about the application, and they do not fade the way the verdict's episodic note does.
2. `propose`, `application`, `work`.
3. `aReadyVerdictIsAPinnedFact` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsProposerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsProposerTest.java) is the first test of `RequirementsProposer`. It exercises the behavior named by that method: a ready verdict is a pinned fact. Other tests in that file: `aVerdictNoAgentWroteIsNotStored`, `aBlankProjectIsRefused`.
