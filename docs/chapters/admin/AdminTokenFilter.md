# AdminTokenFilter

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AdminTokenFilter.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AdminTokenFilter.java).

## The type

Requires an admin token as a bearer token on `/api/admin`, and names the person it stands for on the request, so a decision or an override records who sent it. Each name under `factory.admin.people` has a token of its own; `factory.admin.token`, when set, stands for . With neither, which the local profile ships, the API is open and names nobody. The presented token is compared with every token in full, so neither which one matched nor a token's length is revealed. The path is the decoded, normalized one, so an encoded or path-parameter form cannot skip the check.

Public surface:

- `String PERSON = AdminTokenFilter.class.getName() + ".person"`: The request attribute that names the person whose token the request came with.
- `AdminTokenFilter(Environment environment)`
- `static Optional<String> person(HttpServletRequest request)`: The person whose token the request came with; empty while the API is open.
- `static boolean local(Environment environment)`: The local profile is in effect when it is active, or when no profile was chosen.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `AdminTokenFilter.person` uses `HttpServletRequest`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AdminTokenFilter extends `OncePerRequestFilter`.

## Training

1. What is `AdminTokenFilter` responsible for?
2. Which methods does `AdminTokenFilter` expose?
3. What does the test `eachPersonsTokenNamesThemAndTheSharedTokenStandsForAdmin` cover?

### Answers

1. Requires an admin token as a bearer token on `/api/admin`, and names the person it stands for on the request, so a decision or an override records who sent it.
2. `person`, `local`.
3. `eachPersonsTokenNamesThemAndTheSharedTokenStandsForAdmin` in [factory-app/src/test/java/com/davidparry/factory/admin/AdminTokenFilterTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminTokenFilterTest.java) is the first test of `AdminTokenFilter`. It exercises the behavior named by that method: each persons token names them and the shared token stands for admin. Other tests in that file: `withNoTokenTheApiIsOpenAndNamesNobody`, `aBlankTokenOrATokenTwoNamesShareCannotSayWhoSentIt`, `onlyTheAdminApiIsGuarded`, `anEncodedOrPathParameterFormStillRequiresTheToken`.
