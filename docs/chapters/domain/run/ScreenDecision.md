# ScreenDecision

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenDecision.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenDecision.java).

## The type

One decision the prompt screen made about a text, kept so a replay can show the questions, the scores and whether the verdict was reused from the screen's memory.

Public surface:

- `ScreenDecision(boolean cached, String outcome, String questions, String text, String scores)`

## Training

1. What is `ScreenDecision` responsible for?
2. How is a `ScreenDecision` constructed?
3. Which project types use `ScreenDecision`?

### Answers

1. One decision the prompt screen made about a text, kept so a replay can show the questions, the scores and whether the verdict was reused from the screen's memory.
2. `ScreenDecision(boolean cached, String outcome, String questions, String text, String scores)`
3. [InputScreen](../../adapter/screen/InputScreen.md), [ReplayRecorder](../../adapter/improvement/ReplayRecorder.md) and [ScreenListener](ScreenListener.md).
