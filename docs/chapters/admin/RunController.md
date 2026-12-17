# RunController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/RunController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/RunController.java).

## The type

Starts a run and sends the answer that resumes a waiting one. The pass runs on the caller's thread. The body names the work, its status and its owner. It never includes requirement or answer text.

Annotations: `@RestController`, `@RequestMapping("/api/runs")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `RunController(IntakePump intake, MemoryStore boards, MemoryCodec codec)`
- `RunView start(StartRequest request)`: Starts `request.work()` with its requirements, owner and risk tier.
- `RunView answer(String work, AnswerRequest request)`: Appends an answer and runs one pass, which resumes a run that was waiting.
- `RunView status(String work)`: Where the run stands.

Nested record `RunController.StartRequest`: A start.

- `StartRequest(String work, String text, List<String> contexts, String owner, String riskTier, String application, List<String> publishTo)`

Nested record `RunController.AnswerRequest`: The answer that resumes a waiting run.

- `AnswerRequest(String text)`

Nested record `RunController.RunView`: One run, without its requirement or answer text.

- `RunView(String work, String status, String reason, String owner, String riskTier, List<String> contexts)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RunController uses `CrossOrigin` in this file.

## Training

1. What is `RunController` responsible for?
2. Which methods does `RunController` expose?
3. What does the test `aStartAnAnswerAndAReadReportStatusWithoutTheText` cover?

### Answers

1. Starts a run and sends the answer that resumes a waiting one.
2. `start`, `answer`, `status`.
3. `aStartAnAnswerAndAReadReportStatusWithoutTheText` in [factory-app/src/test/java/com/davidparry/factory/admin/RunControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/RunControllerTest.java) is the first test of `RunController`. It exercises the behavior named by that method: a start an answer and a read report status without the text. Other tests in that file: `aStartMayNameTheContextsItsRunPublishesTo`, `aStartWithoutAnOwnerIsRejectedAndWritesNothing`, `aTokenIsRequiredWhenOneIsSet`, `aBlankTierStartsLowAndATierThisFactoryDoesNotNameIsRefused`, `aBoardWrittenBeforeOwnersAndTiersWereRecordedShowsNeither`, `theKillSwitchReadsAsSetAndCanBeReleased`, `anEngagedKillSwitchStopsTheNextPass`, `aReviewerCanOverruleAScreenEscalation`, `anOverrideIsRecordedAsThePersonTheAdminTokenNamesWhateverTheRequestSays`.
