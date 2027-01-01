# FindingCandidates

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/FindingCandidates.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/FindingCandidates.java).

## The type

Offers the agents that plan and build the most urgent open findings of the application they work on, and the framework findings about that same agent. At most `LIMIT` are offered, and none the screen refuses.

Public surface:

- `String SECTION = "room-for-improvement"`
- `int LIMIT = 5`
- `FindingCandidates(FindingStore store, Set<String> agents, Function<WorkId, String> scopes, Predicate<String> allowed)`
- `CandidateOffer offer(MemoryQuery query)`

## Training

1. What is `FindingCandidates` responsible for?
2. Which methods does `FindingCandidates` expose?
3. Which project types use `FindingCandidates`?

### Answers

1. Offers the agents that plan and build the most urgent open findings of the application they work on, and the framework findings about that same agent.
2. `offer`.
3. [AssuranceConfig](../../config/AssuranceConfig.md).
