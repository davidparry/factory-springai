# HumanRequestController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/HumanRequestController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/HumanRequestController.java).

## The type

The requests a run asked people, for the admin work page: where each stands, its decision, and how each notice about it went. A new link for an open request makes its older links stop working, is sent to the request's inboxes again, and is shown here once, for a lost notice or for trying the page locally.

Annotations: `@RestController`, `@RequestMapping("/api/admin/works/{work}/human-requests")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `HumanRequestController(HumanDesk desk)`
- `List<RequestView> requests(String work)`: Every request on `work`, oldest first.
- `LinkView link(String work, String id)`: A new link for the open request `id`; no link when the request is no longer open.

Nested record `HumanRequestController.RequestView`: One request, without its page or the person's answer.

- `RequestView(String id, String status, String kind, String agent, String step, String rule, int position, String reason, int tries, String title, List<String> outcomes, List<String> inboxes, String openedAt, String expiresAt, String outcome, String decidedAt, List<DeliveryView> deliveries)`

Nested record `HumanRequestController.DeliveryView`: How one notice went.

- `DeliveryView(String inbox, String type, String event, String outcome, int attempts, String error, String at)`

Nested record `HumanRequestController.LinkView`:

- `LinkView(String id, String status, String link)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. HumanRequestController uses `CrossOrigin` in this file.

## Training

1. What is `HumanRequestController` responsible for?
2. Which methods does `HumanRequestController` expose?
3. What does the test `theWorkPageListsEachRequestWithHowItsNoticesWentButNotItsPage` cover?

### Answers

1. The requests a run asked people, for the admin work page: where each stands, its decision, and how each notice about it went.
2. `requests`, `link`.
3. `theWorkPageListsEachRequestWithHowItsNoticesWentButNotItsPage` in [factory-app/src/test/java/com/davidparry/factory/admin/HumanRequestControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/HumanRequestControllerTest.java) is the first test of `HumanRequestController`. It exercises the behavior named by that method: the work page lists each request with how its notices went but not its page. Other tests in that file: `aDecidedRequestShowsItsOutcomeAndWhenItWasDecided`, `aNewLinkReplacesTheOldOneAndIsSentAgain`, `aClosedRequestGetsNoLinkAndAnUnknownOneIsNotFound`, `theAdminTokenGuardsBoth`.
