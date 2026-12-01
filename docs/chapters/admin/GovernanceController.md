# GovernanceController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/GovernanceController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/GovernanceController.java).

## The type

The kill switch for this process. A restart returns it to `factory.governance.kill-switch`.

Annotations: `@RestController`, `@RequestMapping("/api/admin/governance/kill-switch")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `GovernanceController(KillSwitch killSwitch)`
- `KillView killSwitch()`: Whether passes in this process stop before their next step.
- `KillView killSwitch(KillView request)`: Engages or releases the switch until this process stops.

Nested record `GovernanceController.KillView`: Whether the kill switch is engaged.

- `KillView(boolean engaged)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. GovernanceController uses `CrossOrigin` in this file.

## Training

1. What is `GovernanceController` responsible for?
2. Which methods does `GovernanceController` expose?
3. Which tests use `GovernanceController`?

### Answers

1. The kill switch for this process.
2. `killSwitch`.
3. [RunControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/RunControllerTest.java).
