# PublicationPolicy

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/PublicationPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/PublicationPolicy.java).

## The type

Which contexts a run adds what it learned to. A run reads every context its request names; where it writes is decided apart from that, so a run can read a shared context without writing to it. `everyContext()` is the default: a run writes to every context it reads, as runs always have. With `factory.memory.v2.publication.enabled`, `requested()` writes only to the contexts the request names in `RunRequest.publishTo()`.

Annotations: `@FunctionalInterface`.

Public surface:

- `List<ContextId> targets(List<ContextId> contexts, List<ContextId> requested)`: The contexts a run that reads `contexts` and asked to publish to `requested` writes to.
- `static PublicationPolicy everyContext()`: Every context the run reads, whatever it asked to publish to.
- `static PublicationPolicy requested()`: Only the contexts the run asked to publish to, read or not; none when it asked for none.

## Training

1. What is `PublicationPolicy` responsible for?
2. Which methods does `PublicationPolicy` expose?
3. What does the test `byDefaultARunWritesToEveryContextItReadsWhateverItAsked` cover?

### Answers

1. Which contexts a run adds what it learned to.
2. `targets`, `everyContext`, `requested`.
3. `byDefaultARunWritesToEveryContextItReadsWhateverItAsked` in [factory-core/src/test/java/com/davidparry/factory/domain/run/PublicationPolicyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/PublicationPolicyTest.java) is the first test of `PublicationPolicy`. It exercises the behavior named by that method: by default a run writes to every context it reads whatever it asked. Other tests in that file: `whenAskedARunWritesOnlyWhereItAskedReadOrNotAndNowhereWhenItAskedNothing`.
