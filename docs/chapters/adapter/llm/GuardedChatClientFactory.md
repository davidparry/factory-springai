# GuardedChatClientFactory

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/GuardedChatClientFactory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/GuardedChatClientFactory.java).

## The type

Resolves the models an agent may run on and builds a `ChatClient.Builder` for each: the right model, options and the auto-registered `ToolCallingAdvisor`.

Annotations: `@Component`.

Public surface:

- `ChatClient.Builder builderFor(ResolvedModel model)`
- `ResolvedModel resolve(ModelRole role)`: The category's default model checked against its profile.
- `List<ResolvedModel> candidates(AgentId agent, ModelRole role, LlmOptions llm)`: The models an agent may run on, in their configured order: its own merged settings, then the category default if the agent chose another model, then the category's fallbacks.
- `Collection<ResolvedModel> resolvedModels()`: Every model resolved so far, once each: category defaults first, then the agents' candidates.
- `void requireKnownAgents(Collection<AgentId> agents)`: Fails when `factory.models.agents` names an agent no pack defines, because a typo would do nothing.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. GuardedChatClientFactory uses `ObservationRegistry` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. GuardedChatClientFactory uses `Logger` in this file.
- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. `GuardedChatClientFactory.builderFor` uses `ChatClient`.
- **Spring AI `ToolCallingAdvisor`.** Runs the model's tool loop. GuardedChatClientFactory hands Spring AI's auto-configured builder for it to every ChatClient it builds. A contract advisor sits at a higher order so its after-step runs once the tool rounds return. GuardedChatClientFactory uses `ToolCallingAdvisor` in this file.
- **Spring AI observation conventions.** ChatClientObservationConvention and AdvisorObservationConvention name the Micrometer observations for a chat client and its advisors. GuardedChatClientFactory uses `AdvisorObservationConvention` in this file.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. GuardedChatClientFactory uses `ChatModel` in this file.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. GuardedChatClientFactory uses `ChatOptions` in this file.
- **Spring AI `ChatClientBuilderConfigurer`.** Applies the context's ChatClientCustomizer beans to a ChatClient.Builder. GuardedChatClientFactory runs it on the builder it makes for each model. GuardedChatClientFactory uses `ChatClientBuilderConfigurer` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. GuardedChatClientFactory uses `ObjectProvider` in this file.

## Training

1. What is `GuardedChatClientFactory` responsible for?
2. Which methods does `GuardedChatClientFactory` expose?
3. What does the test `claudeGetsEffortAndNoSamplingParameters` cover?

### Answers

1. Resolves the models an agent may run on and builds a `ChatClient.Builder` for each: the right model, options and the auto-registered `ToolCallingAdvisor`.
2. `builderFor`, `resolve`, `candidates`, `resolvedModels`, `requireKnownAgents`.
3. `claudeGetsEffortAndNoSamplingParameters` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/GuardedChatClientFactoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/GuardedChatClientFactoryTest.java) is the first test of `GuardedChatClientFactory`. It exercises the behavior named by that method: claude gets effort and no sampling parameters. Other tests in that file: `theLocalJudgeIsDeterministicAndPinsItsWindow`, `aRoleCanPinASmallerWindowThanTheProfile`, `refusesAJudgeOnAModelThatRejectsSampling`, `refusesAJudgeTemperatureEvenInTheCategoryDefault`, `refusesMoreOutputThanTheModelCanProduce`, `aModelTheCatalogDoesNotAllowIsRefusedNamingTheKey`, `aSampledCloudModelDropsWhatItsProviderTakesNoneOfAndADeprecatedOneStillRuns`, `aKeyNoProviderTakesSaysSoAndOneTwoProvidersTakeNamesBoth`, `aProviderWithoutAPromptCacheIsNotAskedToCache`, `defaultsMaxTokensWithinTheModelsLimit`, `refusesAPinnedWindowOutsideOllamaOrBeyondTheModel`, `effortIsDroppedOutsideAnthropicAndValidatedInside`, `claudeCachesOnlyWhenAskedAndForAsLongAsAsked`, `providersThatCacheEveryPromptByThemselvesAreNotAskedTo`, `aCacheLifetimeIsOneAnthropicKeepsAndIsDroppedWithTheCacheOff`, `aPricedModelAskedToCacheNeedsTheCachesOwnPrices`, `aModelWithoutAProfileFailsWithWhereToAddOne`, `anOllamaNameItsRegistryCanMoveIsRefusedNamingTheKey`, `anOllamaModelWhoseProfilePinsNoBuildIsRefused`, `refusesProviderDefaultsThatWouldSendSamplingToAModelThatRejectsIt`, `everySamplingDefaultIsCheckedAndAProviderMayHaveNoDefaults`, `openAiReasoningModelsGetMaxOutputTokensOnTheResponsesApi`, `ollamaGetsEverySamplingKeyItsSeedAndItsThinkSwitch`, `keysAProviderDoesNotTakeAreDroppedAndTheRestMapped`, `anthropicTakesNoSeedAndOnlyOllamaThinksOnRequest`, `outOfRangeSamplingIsRefusedNamingTheKey`, `theBuilderSendsTheResolvedOptionsToTheModel`, `eachRequestCarriesTheCacheOptionsAndTheProvidersOwnDefaults`, `resolvesEachRoleOnce`, `anAgentWithoutSettingsOfItsOwnRunsOnTheCategoryThenItsFallbacks`, `anAgentOnItsOwnModelFallsBackToTheCategoryDefaultBeforeTheFallbacks`, `thePackSitsBetweenTheCategoryAndTheEnvironmentAndErrorsNameTheLayer`, `anOverrideForAnAgentNoPackDefinesFailsStartup`.
