# HumanRequestController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/HumanRequestController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/HumanRequestController.java).

## The type

The requests a run asked people, for the admin work page: where each stands, its decision, who it came through, and how each notice about it went. New links for an open request make its older links stop working: each of the request's inboxes is sent one of its own again, and one issued to the person whose admin token asked is shown here once, for a lost notice or for trying the page locally. An answer posted here is the same decision the request page records, by the person the admin token names, or `local` while the API is open: the question stays on the request, and the note is what the step reads when it runs again.

Annotations: `@RestController`, `@RequestMapping("/api/admin/works/{work}/human-requests")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `HumanRequestController(HumanDesk desk, AnswerReader reader, RunDriver runs, java.util.concurrent.Executor executor)`
- `List<RequestView> requests(String work)`: Every request on `work`, oldest first.
- `LinkView link(String work, String id, HttpServletRequest http)`: A new link for the open request `id`; no link when the request is no longer open.
- `ResponseEntity<?> answer(String work, String id, String key, JsonNode body, HttpServletRequest http)`: Records an answer to the open request `id`.

Nested record `HumanRequestController.RequestView`: One request.

- `RequestView(String id, String status, String kind, String agent, String step, String rule, int position, String reason, int tries, String title, String question, List<String> outcomes, List<String> inboxes, String openedAt, String expiresAt, String outcome, String response, String decidedAt, String decidedBy, List<DeliveryView> deliveries)`

Nested record `HumanRequestController.DeliveryView`: How one notice went.

- `DeliveryView(String inbox, String type, String event, String outcome, int attempts, String error, String at)`

Nested record `HumanRequestController.LinkView`:

- `LinkView(String id, String status, String link)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `HumanRequestController.link` uses `HttpServletRequest`.
- **SLF4J.** The logging API. Adapters log. The domain does not. HumanRequestController uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `HumanRequestController.answer` uses `ResponseEntity`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. `HumanRequestController.answer` uses `JsonNode`.

## Training

1. What is `HumanRequestController` responsible for?
2. Which methods does `HumanRequestController` expose?
3. What does the test `theWorkPageListsTheQuestionAndHowItsNoticesWent` cover?

### Answers

1. The requests a run asked people, for the admin work page: where each stands, its decision, who it came through, and how each notice about it went.
2. `requests`, `link`, `answer`.
3. `theWorkPageListsTheQuestionAndHowItsNoticesWent` in [factory-app/src/test/java/com/davidparry/factory/admin/HumanRequestControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/HumanRequestControllerTest.java) is the first test of `HumanRequestController`. It exercises the behavior named by that method: the work page lists the question and how its notices went. Other tests in that file: `aDecidedRequestShowsItsOutcomeWhenAndTheInboxWhoseLinkItCameThrough`, `anAnswerRecordsTheNoteAndRunsTheStepAgain`, `anIdempotencyKeyThatIsNotVisibleTextOrIsTooLongIsRefused`, `aFreeFormNoteLeavesTheRequirementBlockerOpenForAReplacement`, `aDecisionTheDeskCannotRecordIsReported`, `newLinksReplaceTheOldOnesEachInboxIsSentItsOwnAndThePersonWhoAskedIsShownTheirs`, `aPersonsOwnTokenNamesThemOnTheirAnswerAndOnTheLinkTheyAreShown`, `aClosedRequestGetsNoLinkAndAnUnknownOneIsNotFound`, `theAdminTokenGuardsBoth`.
