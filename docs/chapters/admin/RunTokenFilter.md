# RunTokenFilter

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/RunTokenFilter.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/RunTokenFilter.java).

## The type

Requires `factory.runs.token` as a bearer token on `/api/runs`, on the intake's `/api/intake` and on the A2A server's `/a2a`. An empty token leaves them open on the local profile; outside it the process refuses to start without one. The agent card stays open, since callers read it to learn that the token is needed. The token is compared without early return so its length is not revealed. The path is the decoded, normalized one, so an encoded or path-parameter form cannot skip the check.

Public surface:

- `RunTokenFilter(Environment environment)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunTokenFilter uses `FilterChain` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RunTokenFilter extends `OncePerRequestFilter`.

## Training

1. What is `RunTokenFilter` responsible for?
2. Where does `RunTokenFilter` live?
3. What does the test `aTokenIsRequiredOnRunsIntakeAndA2a` cover?

### Answers

1. Requires `factory.runs.token` as a bearer token on `/api/runs`, on the intake's `/api/intake` and on the A2A server's `/a2a`.
2. `factory-app/src/main/java/com/davidparry/factory/admin/RunTokenFilter.java`.
3. `aTokenIsRequiredOnRunsIntakeAndA2a` in [factory-app/src/test/java/com/davidparry/factory/admin/RunTokenFilterTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/RunTokenFilterTest.java) is the first test of `RunTokenFilter`. It exercises the behavior named by that method: a token is required on runs intake and a 2a. Other tests in that file: `withNoTokenTheApiIsOpen`, `onlyTheRunIntakeAndA2aPathsAreGuarded`, `anEncodedOrPathParameterFormStillRequiresTheToken`, `aPathThatCannotBeDecodedIsGuarded`.
