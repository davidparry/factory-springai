# HitlController

Package `com.davidparry.factory.hitl`. Source: [factory-app/src/main/java/com/davidparry/factory/hitl/HitlController.java](../../../factory-app/src/main/java/com/davidparry/factory/hitl/HitlController.java).

## The type

The page a person answers a request on calls this, with the link's GUID as a bearer token. Every unknown or malformed token gets the same 404. Opening a request never writes, because mail and chat scanners open links on their own. An answer is checked against the request's schema, recorded once, and answered 202 before the run goes on, because a pass can take minutes; sending it again with the same `Idempotency-Key` and body returns the recorded decision.

Annotations: `@RestController`, `@RequestMapping("/api/hitl/request")`.

Public surface:

- `HitlController(HumanDesk desk, AnswerReader reader, RunDriver runs, Executor executor, JsonMapper json)`
- `ResponseEntity<?> request(String authorization)`: The request the bearer token opens, as the board has it now.
- `ResponseEntity<?> answer(String authorization, String key, HttpServletRequest http)`: Records a person's answer to the request the bearer token opens, once.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. HitlController uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `HitlController.request` uses `ResponseEntity`.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `HitlController.answer` uses `HttpServletRequest`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `HitlController` constructor takes `JsonMapper`.

## Training

1. What is `HitlController` responsible for?
2. Which methods does `HitlController` expose?
3. What does the test `openingARequestShowsItsPageAndFormAndWritesNothing` cover?

### Answers

1. The page a person answers a request on calls this, with the link's GUID as a bearer token.
2. `request`, `answer`.
3. `openingARequestShowsItsPageAndFormAndWritesNothing` in [factory-app/src/test/java/com/davidparry/factory/hitl/HitlControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/hitl/HitlControllerTest.java) is the first test of `HitlController`. It exercises the behavior named by that method: opening a request shows its page and form and writes nothing. Other tests in that file: `everyUnknownOrMalformedLinkGetsTheSameNotFound`, `anAnswerIsRecordedOnceAndTheRunGoesOn`, `anAnswerOutsideTheFormNamesEachFieldAtFault`, `anAnswerNeedsAnIdempotencyKeyAndAKnownLinkAndAFewKilobytesAtMost`, `anExpiredRequestIsGone`, `aRequestOfARunThatEndedIsClosed`, `aRecordedAnswerStandsWhenTheRunCannotBeStarted`, `aRecordedAnswerStandsWhenTheRunFailsToGoOn`, `anAnswerTheDeskRefusesLosesOrCannotRecordYetIsAProblem`, `anAnswerSentWithoutItsLengthIsStillCutAtTheLimit`, `aMalformedRequestIsAProblemWithoutItsCause`.
