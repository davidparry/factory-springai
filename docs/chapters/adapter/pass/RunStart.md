# RunStart

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunStart.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunStart.java).

## The type

Written once, when a run starts: when it started, for its deadline and its status, the memory contexts it draws on and adds to when it completes, and the application it surveys. The application is a local directory or a public git URL, and empty when the run names none.

Public surface:

- `RunStart(long startedAtMillis, List<String> contexts, String application)`
- `RunStart(long startedAtMillis, List<String> contexts)`: A start that names no application.

## Training

1. What is `RunStart` responsible for?
2. How is a `RunStart` constructed?
3. What does the test `aStartKeepsACopyOfItsContexts` cover?

### Answers

1. Written once, when a run starts: when it started, for its deadline and its status, the memory contexts it draws on and adds to when it completes, and the application it surveys.
2. `RunStart(long startedAtMillis, List<String> contexts, String application)`
3. `aStartKeepsACopyOfItsContexts` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunStartTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunStartTest.java) is the first test of `RunStart`. It exercises the behavior named by that method: a start keeps a copy of its contexts. Other tests in that file: `aRunStartsAtATime`.
