# SessionController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/SessionController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/SessionController.java).

## The type

The requirements conversation on this server. A session is the work the agent is iterating, and a poster may name it with a client id or with that work id. The server session id is unique and returns that one conversation. A client id returns every conversation bound to it, which is more than one when the name was reused. A new posting needs the server session id when the client id matches more than one. The thread is read from the board. A start and an answer still run one pass through the intake.

Annotations: `@RestController`, `@RequestMapping("/api/admin/sessions")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `SessionController(IntakePump intake, MemoryStore boards, MemoryCodec codec)`
- `List<SessionSummary> list()`: Every requirements session, oldest first.
- `List<SessionView> session(String id)`: Every session `id` names, each with its interactions.
- `SessionView start(StartRequest request)`: Starts `request`'s requirements.
- `SessionView interact(String id, InteractionRequest request)`: Appends a posting and runs one pass.

Nested record `SessionController.StartRequest`: A start.

- `StartRequest(String clientId, String serverSessionId, String text, List<String> contexts, String owner, String riskTier, String application)`
- `StartRequest(String clientId, String serverSessionId, String text, List<String> contexts, String owner, String riskTier)`: A start that names no application.

Nested record `SessionController.InteractionRequest`: The posting that continues a session.

- `InteractionRequest(String text)`

Nested record `SessionController.SessionSummary`: One session, without its conversation.

- `SessionSummary(String clientId, String serverSessionId, String status, String reason)`

Nested record `SessionController.SessionView`: One session and the postings and readiness replies on its board, oldest first.

- `SessionView(String clientId, String serverSessionId, String status, String reason, String owner, String riskTier, List<Interaction> interactions)`

Nested record `SessionController.Interaction`: One turn.

- `Interaction(long sequence, String side, String kind, String text, List<String> questions)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. SessionController uses `CrossOrigin` in this file.

## Training

1. What is `SessionController` responsible for?
2. Which methods does `SessionController` expose?
3. What does the test `aStartReturnsTheThreadAndEitherIdReadsAndContinuesIt` cover?

### Answers

1. The requirements conversation on this server.
2. `list`, `session`, `start`, `interact`.
3. `aStartReturnsTheThreadAndEitherIdReadsAndContinuesIt` in [factory-app/src/test/java/com/davidparry/factory/admin/SessionControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/SessionControllerTest.java) is the first test of `SessionController`. It exercises the behavior named by that method: a start returns the thread and either id reads and continues it. Other tests in that file: `aStartWithNoClientIdIsListedAndReadByItsServerSessionId`, `aStartThatOmitsTheServerSessionIdMintsOne`, `anUnknownIdAndACrossBindingAndABadStartAreRefused`, `aReusedClientIdReturnsEverySessionAndAPostNeedsTheServerSessionId`, `aVerdictWithoutAStatusOrARationaleIsStillAnAgentTurn`, `aRecordedWorkWithNoRunIsListedWithoutAStatus`, `aTokenIsRequiredWhenOneIsSet`.
