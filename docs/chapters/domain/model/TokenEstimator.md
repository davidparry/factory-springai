# TokenEstimator

Package `com.davidparry.factory.domain.model`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/model/TokenEstimator.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/model/TokenEstimator.java).

## The type

Counts tokens close enough to the model's own tokenizer to budget a prompt before it is sent.

Annotations: `@FunctionalInterface`.

Public surface:

- `int estimate(String text)`: About how many tokens `text` takes in a prompt.

Implemented by [CalibratedTokenEstimator](../../adapter/llm/CalibratedTokenEstimator.md) and [JTokkitTokenEstimator](../../adapter/llm/JTokkitTokenEstimator.md).

## Training

1. What is `TokenEstimator` responsible for?
2. Which methods does `TokenEstimator` expose?
3. Which classes implement `TokenEstimator`?

### Answers

1. Counts tokens close enough to the model's own tokenizer to budget a prompt before it is sent.
2. `estimate`.
3. `CalibratedTokenEstimator`, `JTokkitTokenEstimator`.
