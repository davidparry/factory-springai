# IntakeController

Package `com.davidparry.factory.intake`. Source: [factory-app/src/main/java/com/davidparry/factory/intake/IntakeController.java](../../../factory-app/src/main/java/com/davidparry/factory/intake/IntakeController.java).

## The type

Work that arrives as an event: a CloudEvents 1.0 event at `POST /api/intake/events`, or an Alertmanager v4 webhook at `POST /api/intake/alertmanager`, both behind `factory.runs.token`. Every delivery is validated before any is stored. The board keeps each accepted message and its deduplication marker together; the caller gets 202 without waiting for a run. A delivery already taken is listed as a duplicate. The body names the works, never their text.

Annotations: `@RestController`, `@ConditionalOnBooleanProperty("factory.intake.enabled")`, `@RequestMapping("/api/intake")`.

Public surface:

- `IntakeController(IntakeInbox inbox)`
- `ResponseEntity<Receipt> event(CloudEvent event)`: Queues the start or answer a CloudEvent delivers.
- `ResponseEntity<Receipt> alerts(AlertmanagerPayload payload)`: Queues a start for each firing alert of an Alertmanager webhook.

Nested record `IntakeController.Receipt`: What a request left on the run intake, by work id.

- `Receipt(List<String> queued, List<String> duplicates)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. IntakeController uses `ConditionalOnBooleanProperty` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `IntakeController.event` uses `ResponseEntity`.

## Training

1. What is `IntakeController` responsible for?
2. Which methods does `IntakeController` expose?
3. What does the test `anEventIsQueuedAndAnswered202WithoutAPassAndOnlyOnce` cover?

### Answers

1. Work that arrives as an event: a CloudEvents 1.0 event at `POST /api/intake/events`, or an Alertmanager v4 webhook at `POST /api/intake/alertmanager`, both behind `factory.runs.token`.
2. `event`, `alerts`.
3. `anEventIsQueuedAndAnswered202WithoutAPassAndOnlyOnce` in [factory-app/src/test/java/com/davidparry/factory/intake/IntakeControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/intake/IntakeControllerTest.java) is the first test of `IntakeController`. It exercises the behavior named by that method: an event is queued and answered 202 without a pass and only once. Other tests in that file: `aWebhookQueuesEachFiringAlertOnceAndNoResolvedOne`, `aRequestThePumpWouldRefuseQueuesAndMarksNothing`, `aRequestTheIntakeCannotReadIsRefused`, `aDeliveryTheBoardCouldNotStoreIsTakenWhenItComesAgain`, `aDeliveryTooLargeToPersistIsRefusedWithoutTakingItsKey`, `theRunTokenGuardsTheIntake`.
