# ModelStartupCheck

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ModelStartupCheck.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ModelStartupCheck.java).

## The type

Checks the model settings against the model profiles once the context is up, so a limit no model can honour or a budget nothing could count against fails startup instead of the first request, and a routing setting that would do nothing says so. What the settings get wrong on their own, `ModelsProperties` refuses as it is bound. Nothing here touches the network.

Public surface:

- `void afterSingletonsInstantiated()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ModelStartupCheck uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ModelStartupCheck implements `SmartInitializingSingleton`.

## Training

1. What is `ModelStartupCheck` responsible for?
2. Which methods does `ModelStartupCheck` expose?
3. What does the test `everyCategoryIsResolvedAgainstItsProfileSoALimitNoModelHonoursFailsStartup` cover?

### Answers

1. Checks the model settings against the model profiles once the context is up, so a limit no model can honour or a budget nothing could count against fails startup instead of the first request, and a routing setting that would do nothing says so.
2. `afterSingletonsInstantiated`.
3. `everyCategoryIsResolvedAgainstItsProfileSoALimitNoModelHonoursFailsStartup` in [factory-core/src/test/java/com/davidparry/factory/config/ModelStartupCheckTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ModelStartupCheckTest.java) is the first test of `ModelStartupCheck`. It exercises the behavior named by that method: every category is resolved against its profile so a limit no model honours fails startup. Other tests in that file: `aCostBudgetOnAModelWithoutPricesFailsStartupBeforeAnyModelIsResolved`, `anAgentCostBudgetOnAModelWithoutPricesFailsStartupBeforeAnyModelIsResolved`, `routingThatWouldDoNothingAsWrittenIsLogged`, `budgetAwareRoutingWithABudgetIsQuiet`.
