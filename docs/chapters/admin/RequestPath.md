# RequestPath

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/RequestPath.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/RequestPath.java).

## The type

The decoded, semicolon-stripped, dot-normalized path a filter matches. `getRequestURI()` is the raw request target, so `/%61pi/runs` and `/api;x=1/runs` would miss a prefix check and still reach the handler. A path that cannot be decoded, or that walks above the root, is empty, and the filter treats that as a match.

Public surface:

- `static Optional<String> within(HttpServletRequest request)`: Empty when the path cannot be decoded or normalized, so a caller fails closed.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `RequestPath.within` uses `HttpServletRequest`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RequestPath uses `UrlPathHelper` in this file.

## Training

1. What is `RequestPath` responsible for?
2. Which methods does `RequestPath` expose?
3. What does the test `theHelperExistsForCoverageOfItsConstructor` cover?

### Answers

1. The decoded, semicolon-stripped, dot-normalized path a filter matches.
2. `within`.
3. `theHelperExistsForCoverageOfItsConstructor` in [factory-app/src/test/java/com/davidparry/factory/admin/RequestPathTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/RequestPathTest.java) is the first test of `RequestPath`. It exercises the behavior named by that method: the helper exists for coverage of its constructor. Other tests in that file: `aPlainPathIsUnchanged`, `anEncodedSegmentAndAPathParameterDecodeToTheSamePath`, `dotsAndDuplicateSlashesAreNormalized`, `aPathThatWalksAboveTheRootOrCannotBeDecodedIsUnknown`, `aContextPathIsRemovedBeforeMatching`, `atOrUnderMatchesThePrefixAndItsChildren`.
