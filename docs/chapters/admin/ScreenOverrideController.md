# ScreenOverrideController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/ScreenOverrideController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/ScreenOverrideController.java).

## The type

A person overrules the texts on one work that the screen still refuses, and the run is driven again. The allowance lasts for this process; the work's board records who allowed it. The reviewer is the person the admin token names, whatever the request says. While the API is open, as on the local profile without a token, it is the name in the request, which nothing checks.

Annotations: `@RestController`, `@RequestMapping("/api/admin/screen-overrides")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `ScreenOverrideController(ScreenOverride override, MemoryStore boards, MemoryCodec codec)`
- `RunController.RunView override(OverrideRequest request, HttpServletRequest http)`: Allows the refused texts on `request.work()` and runs one pass.

Nested record `ScreenOverrideController.OverrideRequest`: The work to overrule, and while the API is open the person who overruled it; a token's person stands in for `reviewer` otherwise.

- `OverrideRequest(String work, String reviewer)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `ScreenOverrideController.override` uses `HttpServletRequest`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ScreenOverrideController uses `CrossOrigin` in this file.

## Training

1. What is `ScreenOverrideController` responsible for?
2. Which methods does `ScreenOverrideController` expose?
3. Which tests use `ScreenOverrideController`?

### Answers

1. A person overrules the texts on one work that the screen still refuses, and the run is driven again.
2. `override`.
3. [RunControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/RunControllerTest.java).
