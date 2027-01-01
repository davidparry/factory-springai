# Assurance

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/Assurance.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/Assurance.java).

## The type

Assurance as a run and the admin API use it: it marks new runs, runs the Security Agent at each checkpoint and on its own, and keeps what runtime checks and failed gates found.

Public surface:

- `Assurance NONE = new Assurance(null, null, null, null, null, null, "")`: Assurance that marks no run and reviews nothing, for a driver built without it.
- `Assurance(AgentCatalog catalog, MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener, SecurityScanner scanner, String permissions)`
- `Assurance(AgentCatalog catalog, MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener, SecurityScanner scanner, String permissions, boolean autoApprove)`
- `boolean autoApprove()`: Whether a critical proposal is accepted as the first requirement without a person.
- `static String permissions(List<AgentPack> packs)`: The factory's own agent and tool permissions, as the baseline reads them.
- `static Assurance returning(java.util.function.BiFunction<String, SecurityEvidence, SecurityReport> review)`: Assurance whose reviews return what `review` says and record nothing, for a test of the steps.
- `void begin(RunBoard board)`
- `SecurityReport review(RunBoard board, AgentSession session, String checkpoint, SecurityEvidence evidence, List<String> required, String subject)`: Reviews `subject` at `checkpoint`.
- `SecurityReport standalone(String repository)`: Reviews one repository outside any run.
- `void violated(RunBoard board, String agent, Violation violation)`
- `void failed(RunBoard board, String agent, String reason)`

## Training

1. What is `Assurance` responsible for?
2. Which methods does `Assurance` expose?
3. Which project types use `Assurance`?

### Answers

1. Assurance as a run and the admin API use it: it marks new runs, runs the Security Agent at each checkpoint and on its own, and keeps what runtime checks and failed gates found.
2. `autoApprove`, `permissions`, `returning`, `begin`, `review`, `standalone`, `violated`, `failed`.
3. [AssuranceConfig](../../config/AssuranceConfig.md), [AssuranceController](../../admin/AssuranceController.md) and [AssuredImprovement](AssuredImprovement.md).
