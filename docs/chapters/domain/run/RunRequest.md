# RunRequest

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunRequest.java).

## The type

Starts or resumes the run for a work. The contexts are fixed at the first start; a resumed run keeps the ones it started with. The owner and risk tier are recorded on that first start when either is present. `application` is the optional locator of the tree the technical design reads, also fixed at that first start. Callers that omit it leave it blank. `publishTo` names the contexts the run asks to add what it learned to, fixed at the first start too; a `PublicationPolicy` decides what the run writes to.

Public surface:

- `RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier, String application, List<ContextId> publishTo)`
- `RunRequest(WorkId work, List<ContextId> contexts)`: A request that names no owner, no risk tier and no application.
- `RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier)`: A request that names no application.
- `RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier, String application)`: A request that asks to publish nowhere in particular.
- `static RunRequest of(WorkId work, ContextId... contexts)`

## Training

1. What is `RunRequest` responsible for?
2. Which methods does `RunRequest` expose?
3. What does the test `missingContextsAreNoneAndAMissingOwnerIsBlank` cover?

### Answers

1. Starts or resumes the run for a work.
2. `of`.
3. `missingContextsAreNoneAndAMissingOwnerIsBlank` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunRequestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunRequestTest.java) is the first test of `RunRequest`. It exercises the behavior named by that method: missing contexts are none and a missing owner is blank. Other tests in that file: `theContextsAreCopiedAndTheOwnerTrimmed`, `aRequestThatNamesNoContextsToPublishToNamesNoneAndOneThatDoesKeepsACopy`.
