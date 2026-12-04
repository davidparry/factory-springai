# HitlConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/HitlConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/HitlConfig.java).

## The type

A person in the loop: the inboxes a request's link is sent to, the desk a person's answer is recorded at, which answers the run's Embabel wait, and the sweep that expires a wait nobody answered. Startup fails when a rule names an inbox `factory.hitl.inboxes` does not have, or reaches nobody, or when an inbox's settings are refused.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(HitlProperties.class)`.

Beans:

- `RequestTokens requestTokens()`
- `MemoryInbox.Deliveries memoryInboxDeliveries()`
- `InboxNotifier humanNotifier(HitlProperties properties, HumanRulebook rules, SecretSource secrets, ObjectProvider<JavaMailSender> mail, HumanLinks links, Clock clock, Sleeper sleeper, MemoryInbox.Deliveries deliveries, ObjectProvider<NoticeListener> listeners)`: Sends notices on virtual threads of its own, not on an `Executor` bean, which would turn off Boot's `applicationTaskExecutor`.
- `HumanDesk humanDesk(AgentPlatform platform, AgentProcessRepository processes, RequestTokens tokens, HumanLinks links, HumanRequests requests, HumanNotifier notifier, ObjectProvider<PassListener> listeners, RunLocks locks, Clock clock, HitlProperties properties)`: The platform is resolved on first use: the desk is one of the event listeners the platform is built with.
- `AnswerReader answerReader()`
- `WaitSweeper waitSweeper(SnapshotIndex index, AgentPlatform platform, HumanDesk desk, Runs runs)`
- `SmartLifecycle waitSweeps(WaitSweeper sweeper, HitlProperties properties)`: Runs the sweep every `factory.hitl.sweep-every`, on a daemon thread of its own.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. HitlConfig uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. HitlConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. HitlConfig uses `EnableConfigurationProperties` in this file.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `HitlConfig`: `AgentPlatform` in `humanDesk` and `waitSweeper`.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `HitlConfig`: `AgentProcessRepository` in `humanDesk`.

## Training

1. What is `HitlConfig` responsible for?
2. Which beans does `HitlConfig` define?
3. What does the test `theLinkBaseDefaultsToTheLocalPageAndListsAreNeverNull` cover?
4. Which Embabel pieces does `HitlConfig` use, and where?

### Answers

1. A person in the loop: the inboxes a request's link is sent to, the desk a person's answer is recorded at, which answers the run's Embabel wait, and the sweep that expires a wait nobody answered.
2. `requestTokens`, `memoryInboxDeliveries`, `humanNotifier`, `humanDesk`, `answerReader`, `waitSweeper`, `waitSweeps`.
3. `theLinkBaseDefaultsToTheLocalPageAndListsAreNeverNull` in [factory-core/src/test/java/com/davidparry/factory/config/HitlConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/HitlConfigTest.java) is the first test of `HitlConfig`. It exercises the behavior named by that method: the link base defaults to the local page and lists are never null. Other tests in that file: `everyRuleReachesAnInboxThatExists`, `aRuleThatReachesNobodyOrAnUnknownInboxStopsStartup`.
4. Embabel platform and processes: `AgentPlatform` in `humanDesk` and `waitSweeper`. Embabel process repository: `AgentProcessRepository` in `humanDesk`.
