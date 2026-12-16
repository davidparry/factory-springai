# ImprovementPrompts

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/ImprovementPrompts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/ImprovementPrompts.java).

## The type

What the improvement agents are asked, and the paths a draft may change. The replay leaves out judgments and the improvement agents' own calls, and a draft's files must be an allowlisted change of the kind triage named for the agent it named. Triage, draft and review run on the `decision` model role that readiness, the catalog and traceability also run on, so the review is a second pass rather than an independent one, and a code change may edit any class under `factory-core/src/main/java/`, the guards included.

Package-private and protected members:

- `String system(AgentId agent)`: The composed system prompt of `agent`'s pack, or an instruction to reply in JSON when it has none.
- `static String transcript(List<ReplayTurn> turns, String metrics)`: The pass as triage reads it: each turn but judgments and improvement calls, then the pass's metrics.
- `static String fallback(List<ReplayTurn> turns)`: The first agent that ran in the pass, or `screen` when only the screen did.
- `static String triage(String replay)`
- `String draft(Triage triage, String replay, List<Judgment> prior, String rejected)`
- `String review(Triage triage, Draft draft, String replay)`
- `boolean accepted(Triage triage, Draft draft, Review review)`: Whether review accepted the draft and its files are an allowlisted change of triage's kind.
- `String rejection(Triage triage, Draft draft, Review review)`: Why the draft goes back to be drafted again, for the draft agent's next request.

## Training

1. What is `ImprovementPrompts` responsible for?
2. Which package-private or protected methods does `ImprovementPrompts` declare?
3. What does the test `metricsAreAddedOnceAndOnlyWhenThePassHasThem` cover?

### Answers

1. What the improvement agents are asked, and the paths a draft may change.
2. `system`, `transcript`, `fallback`, `triage`, `draft`, `review`, `accepted`, `rejection`.
3. `metricsAreAddedOnceAndOnlyWhenThePassHasThem` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/ImprovementPromptsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/ImprovementPromptsTest.java) is the first test of `ImprovementPrompts`. It exercises the behavior named by that method: metrics are added once and only when the pass has them. Other tests in that file: `theFallbackIsTheFirstTurnOfAnAgentThatRan`, `aChangeThatIsNotAFileChangeMayEditNoFile`.
