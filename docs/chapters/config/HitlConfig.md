# HitlConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/HitlConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/HitlConfig.java).

## The type

A person in the loop: the rules each pack's `human` block holds, the gate the coordinator stops at, the inboxes a request's link is sent to, and the desk a person's answer is recorded at. Startup fails when a rule names an inbox `factory.hitl.inboxes` does not have, or reaches nobody, or when an inbox's settings are refused.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(HitlProperties.class)`.

Beans:

- `HumanRulebook humanRulebook(ClasspathAgentPackLoader packs)`
- `RequestTokens requestTokens()`
- `MemoryInbox.Deliveries memoryInboxDeliveries()`
- `InboxNotifier humanNotifier(HitlProperties properties, HumanRulebook rules, SecretSource secrets, ObjectProvider<JavaMailSender> mail, MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, MemoryInbox.Deliveries deliveries, ObjectProvider<NoticeListener> listeners)`: Sends notices on virtual threads of its own, not on an `Executor` bean, which would turn off Boot's `applicationTaskExecutor`.
- `HumanGate humanGate(HumanRulebook rules, RequestTokens tokens, MemoryStore memory, MemoryCodec codec, HumanNotifier notifier, Clock clock, HitlProperties properties)`
- `HumanDesk humanDesk(MemoryStore memory, MemoryCodec codec, RequestTokens tokens, HumanNotifier notifier, ObjectProvider<RunObserver> observers, Clock clock, HitlProperties properties)`
- `AnswerReader answerReader()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. HitlConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. HitlConfig uses `EnableConfigurationProperties` in this file.

## Training

1. What is `HitlConfig` responsible for?
2. Which beans does `HitlConfig` define?
3. What does the test `theLinkBaseDefaultsToTheLocalPageAndListsAreNeverNull` cover?

### Answers

1. A person in the loop: the rules each pack's `human` block holds, the gate the coordinator stops at, the inboxes a request's link is sent to, and the desk a person's answer is recorded at.
2. `humanRulebook`, `requestTokens`, `memoryInboxDeliveries`, `humanNotifier`, `humanGate`, `humanDesk`, `answerReader`.
3. `theLinkBaseDefaultsToTheLocalPageAndListsAreNeverNull` in [factory-core/src/test/java/com/davidparry/factory/config/HitlConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/HitlConfigTest.java) is the first test of `HitlConfig`. It exercises the behavior named by that method: the link base defaults to the local page and lists are never null. Other tests in that file: `everyRuleReachesAnInboxThatExists`, `aRuleThatReachesNobodyOrAnUnknownInboxStopsStartup`.
