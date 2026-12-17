# Authority

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Authority.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Authority.java).

## The type

How much a statement counts when it disagrees with another under the same `FactKey`, weakest first. Under a `FactAdmissionPolicy` a statement replaces the active one only with at least its authority; a weaker one is kept beside it as `PropositionStatus.CONTESTED`. Pinning only keeps a proposition from fading and gives it no authority.

Public surface:

- `INFERENCE`: Derived by the factory, such as a topic view.
- `AGENT_OBSERVATION`: What an agent observed or judged, such as a readiness verdict or a survey of a repository.
- `HUMAN_ANSWER`: A person's answer to a task's question: it settles that question and sets no policy.
- `ACCEPTED_REQUIREMENT`: Requirements a run accepted.
- `APPROVED_POLICY`: A rule approved by a person who may set it.
- `boolean atLeast(Authority other)`
- `static Authority of(String producer)`: The authority of a proposition stored without one, from the kind of its producer as `Producer#toString()` renders it: a person's statement is an answer, an agent's an observation, and anything else an inference.

## Training

1. What is `Authority` responsible for?
2. Which methods does `Authority` expose?
3. What does the test `authorityRunsFromAnInferenceUpToAnApprovedPolicy` cover?

### Answers

1. How much a statement counts when it disagrees with another under the same `FactKey`, weakest first.
2. `atLeast`, `of`.
3. `authorityRunsFromAnInferenceUpToAnApprovedPolicy` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/AuthorityTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/AuthorityTest.java) is the first test of `Authority`. It exercises the behavior named by that method: authority runs from an inference up to an approved policy. Other tests in that file: `withoutAnAuthorityAPropositionTakesItsProducers`.
