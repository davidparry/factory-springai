# ScreenOverrideController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/ScreenOverrideController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/ScreenOverrideController.java).

## The type

A person overrules the texts on one work that the screen still refuses, and the run is driven again. The allowance lasts for this process.

Annotations: `@RestController`, `@RequestMapping("/api/admin/screen-overrides")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `ScreenOverrideController(ScreenOverride override, MemoryStore boards, MemoryCodec codec)`
- `RunController.RunView override(OverrideRequest request)`: Allows the refused texts on `request.work()` and runs one pass.

Nested record `ScreenOverrideController.OverrideRequest`: The work to overrule and the person who overruled it.

- `OverrideRequest(String work, String reviewer)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ScreenOverrideController uses `CrossOrigin` in this file.

## Training

1. What is `ScreenOverrideController` responsible for?
2. Which methods does `ScreenOverrideController` expose?
3. Which tests use `ScreenOverrideController`?

### Answers

1. A person overrules the texts on one work that the screen still refuses, and the run is driven again.
2. `override`.
3. [RunControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/RunControllerTest.java).
