# ScreenAllowance

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenAllowance.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenAllowance.java).

## The type

One entry of the `overrides` slice, written as `Producer.human()`: a person overruled the screen on the work.

Public surface:

- `ScreenAllowance(String by, int texts, long allowedAtMillis)`

## Training

1. What is `ScreenAllowance` responsible for?
2. How is a `ScreenAllowance` constructed?
3. Which project types use `ScreenAllowance`?

### Answers

1. One entry of the `overrides` slice, written as `Producer.human()`: a person overruled the screen on the work.
2. `ScreenAllowance(String by, int texts, long allowedAtMillis)`
3. [RunBoard](RunBoard.md) and [ScreenOverride](ScreenOverride.md).
