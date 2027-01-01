# AssuranceController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AssuranceController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AssuranceController.java).

## The type

The assurance an admin reads: a run's security rating, the findings kept across runs, and a security review of one repository on its own.

Annotations: `@RestController`, `@RequestMapping("/api/admin")`.

Public surface:

- `AssuranceController(Assurance assurance, FindingStore findings, MemoryStore memory, MemoryCodec codec)`
- `Rating security(String work)`: The security rating of one run, from the checkpoints it has passed.
- `List<Finding> findings()`: Every finding kept for later runs, the most urgent first.
- `SecurityReport review(Review request)`: A security review of one repository, outside any run.

Nested record `AssuranceController.Review`: The repository to review.

- `Review(String repository)`

Nested record `AssuranceController.Rating`: A run's security rating.

- `Rating(int score, String grade, double confidence, boolean blocked, int checkpoints)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AssuranceController uses `GetMapping` in this file.

## Training

1. What is `AssuranceController` responsible for?
2. Which methods does `AssuranceController` expose?
3. What does the test `aRunWithNoSecurityCheckpointIsUnrated` cover?

### Answers

1. The assurance an admin reads: a run's security rating, the findings kept across runs, and a security review of one repository on its own.
2. `security`, `findings`, `review`.
3. `aRunWithNoSecurityCheckpointIsUnrated` in [factory-app/src/test/java/com/davidparry/factory/admin/AssuranceControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/AssuranceControllerTest.java) is the first test of `AssuranceController`. It exercises the behavior named by that method: a run with no security checkpoint is unrated. Other tests in that file: `theRatingComesFromTheLastSuccessfulSecurityReview`, `aReviewTheAgentRecordedStillRatesTheRun`, `findingsAreReturnedMostUrgentFirst`, `aStandaloneReviewReturnsTheReportForThatRepository`.
