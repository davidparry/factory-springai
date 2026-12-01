# ScreenListener

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenListener.java).

## The type

Hears each decision the prompt screen makes. The screen itself does not store it.

Annotations: `@FunctionalInterface`.

Public surface:

- `void heard(ScreenDecision decision)`: The screen decided `decision`.
- `static ScreenListener none()`: A listener that keeps nothing.

## Training

1. What is `ScreenListener` responsible for?
2. Which methods does `ScreenListener` expose?
3. Which project types use `ScreenListener`?

### Answers

1. Hears each decision the prompt screen makes.
2. `heard`, `none`.
3. [CloudConfig](../../config/CloudConfig.md), [ImprovementConfig](../../config/ImprovementConfig.md) and [PromptScreen](PromptScreen.md).
