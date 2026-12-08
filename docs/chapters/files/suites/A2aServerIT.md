# A2aServerIT

Integration suite in `factory-app`, package `com.davidparry.factory.a2a`. Source: [factory-app/src/integration/java/com/davidparry/factory/a2a/A2aServerIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/a2a/A2aServerIT.java).

## The suite

Another agent's view of the factory, over HTTP with the A2A SDK's own client: it reads the public card, signs its calls with the run token the card asks for, answers the readiness question the task comes back with, and gets the design as the task's artifacts. The run is the one `/api/runs` reports. The models are scripted, so nothing leaves this machine.

Annotations: `@SpringBootTest(classes = FactoryApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = { "factory.a2a.enabled=true", "factory.runs.token=" + A2aServerIT.TOKEN })`, `@ActiveProfiles("local")`, `@Import({ ScriptedModels.class, A2aServerIT.ScriptedScreen.class, com.davidparry.factory.testsupport.NoCheckout.class })`, `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `anotherAgentAnswersTheReadinessQuestionAndGetsTheDesign`: Another agent answers the readiness question and gets the design.
- `aCallerWithoutTheRunTokenIsRefusedBeforeAnyRunStarts`: A caller without the run token is refused before any run starts.

## Training

1. What does `A2aServerIT` prove?
2. Which tests does `A2aServerIT` run?
3. How do you run `A2aServerIT`?

### Answers

1. Another agent's view of the factory, over HTTP with the A2A SDK's own client: it reads the public card, signs its calls with the run token the card asks for, answers the readiness question the task comes back with, and gets the design as the task's artifacts.
2. `anotherAgentAnswersTheReadinessQuestionAndGetsTheDesign`, `aCallerWithoutTheRunTokenIsRefusedBeforeAnyRunStarts`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
