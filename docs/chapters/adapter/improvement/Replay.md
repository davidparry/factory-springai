# Replay

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/Replay.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/Replay.java).

## The type

The pass the current thread is recording, and the store those rows go to. A factory pass binds a frame in `ImprovementRunObserver`; model, tool and screen calls append to it. An improvement agent's own calls are not recorded, and a thread with no open pass records nothing. Prompt text is not logged.

Public surface:

- `static void use(ImprovementStore next)`: Later recordings go to `next`.
- `static void open(UUID passId)`: Starts recording `passId` on this thread.
- `static void close()`: Stops recording on this thread.
- `static boolean nest(String agent)`: Records the next calls as `agent`'s, nested under the agent already on the thread.
- `static void unnest(boolean nested)`: Pops the frame `nest` pushed when `nested` is true.
- `static void attempt(int number)`: The attempt number later model and tool rows carry.
- `static void model(String model, String prompt, String reply)`: One model turn: the prompt the model was given and the reply it sent back.
- `static void tool(String name, String input, String raw, String capped)`: One tool call: the arguments, the result the tool returned, and the text the model was shown.
- `static void screen(ScreenDecision decision)`: One screen decision.
- `static void context(String model, List<String> included, List<String> omitted)`: The context entries a call kept and the ones it left out.
- `static void pack(String text)`: The pack text that was in force for the current agent.
- `static void metrics(String text)`: The pass's metric snapshot.
- `static boolean improvementAgent(String agent)`: An improvement-workflow agent, whose calls must not be recorded, so it cannot enqueue itself.

## Training

1. What is `Replay` responsible for?
2. Which methods does `Replay` expose?
3. What does the test `aThreadWithNoOpenPassRecordsNothing` cover?

### Answers

1. The pass the current thread is recording, and the store those rows go to.
2. `use`, `open`, `close`, `nest`, `unnest`, `attempt`, `model`, `tool`, `screen`, `context`, `pack`, `metrics`, `improvementAgent`.
3. `aThreadWithNoOpenPassRecordsNothing` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ReplayTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ReplayTest.java) is the first test of `Replay`. It exercises the behavior named by that method: a thread with no open pass records nothing. Other tests in that file: `aNullStoreRecordsNothingAndANestWithoutAnAgentPushesNoFrame`.
