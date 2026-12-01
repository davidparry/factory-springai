# ChangeKind

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/ChangeKind.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/ChangeKind.java).

## The type

What a judgment asks for next: a pack change, a code change, a configuration change, instructions a person follows, or no change. A pack, code, or configuration change is opened as a pull request only after review accepts it, publishing is on, and every path is allowed.

Public surface:

- `CODE`
- `CONFIGURATION`
- `PACK`
- `INSTRUCTION`
- `NONE`
- `String code()`: The name the model is asked to reply with.
- `boolean publishable()`: A pack, code, or configuration change can be opened as a pull request.
- `static ChangeKind parse(String code)`: `pack`, `code`, `configuration`, `instruction` or `none`.

## Training

1. What is `ChangeKind` responsible for?
2. Which methods does `ChangeKind` expose?
3. What does the test `eachKindIsReadFromTheNameTheModelRepliesWith` cover?

### Answers

1. What a judgment asks for next: a pack change, a code change, a configuration change, instructions a person follows, or no change.
2. `code`, `publishable`, `parse`.
3. `eachKindIsReadFromTheNameTheModelRepliesWith` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/ChangeKindTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/ChangeKindTest.java) is the first test of `ChangeKind`. It exercises the behavior named by that method: each kind is read from the name the model replies with. Other tests in that file: `onlyAPackCodeOrConfigurationChangeCanBeOpenedAsAPullRequest`, `aMissingOrUnknownKindIsRefused`.
