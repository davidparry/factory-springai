# ProviderSupport

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ProviderSupport.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ProviderSupport.java).

## The type

Everything that differs from one model provider to the next: its chat model, the options and settings it takes, what its errors and headers say, where it publishes model limits, and how it names finish reasons. There is one bean per provider, so a provider is added with a `ModelProvider` constant and one of these, and no other class branches on the provider.

Public surface:

- `Set<String> OPTIONAL_KEYS`: Keys a provider may not take, each named the way `factory.models` names it.
- `ModelProvider provider()`: The provider this support answers for.
- `Optional<ChatModel> chatModel()`: The chat model the provider's starter configured; empty when the starter configured none.
- `ChatOptions.Builder<?> options(ResolvedModel model)`: The provider's own options builder, holding the model, the output limit and the keys only it takes.
- `Set<String> keys()`: Which of `OPTIONAL_KEYS` the provider sends; the others are dropped or refused.
- `default void requireServable(ModelSettings.Merged merged, ModelProfile profile)`: Refuses settings the provider would not serve as profiled, naming the key to fix.
- `default Optional<StepFailure> classify(Throwable error)`: What one of the provider's own exceptions means; empty for any other exception.
- `default boolean contextFull(String body)`: Whether an error body says the request does not fit the model's window.
- `default Optional<Duration> retryAfter(Throwable error)`: How long one of the provider's own exceptions asked callers to wait.
- `default Optional<ModelLimitsSource> limitsSource()`: Where the provider publishes its models' limits; empty when it publishes none.
- `default List<String> missingCapabilities(ResolvedModel model, Set<String> capabilities)`: What the model's settings rely on that its reported capabilities leave out, as notes for the limits check.
- `default boolean cutsLongPrompts()`: Whether the provider may drop the start of a prompt that overflows the window and answer as if nothing happened, so a reply that read far fewer tokens than were sent has to be refused.
- `default boolean cachesByItself()`: Whether the provider caches the prompts it is sent without being asked, so no setting turns its cache on or off and any call may read the calls before it.
- `default PromptUsage promptUsage(Usage usage)`: One reply's prompt tokens by how the provider bills them.
- `FinishReasons finishReasons()`: How the provider names the reasons a reply ends; any but a normal end fails the attempt.
- `static long count(Number reported)`: A token count a provider may leave out, as 0 when it does.

Implemented by [AnthropicSupport](AnthropicSupport.md), [ModelJarsSupport](../modeljars/ModelJarsSupport.md), [OllamaSupport](OllamaSupport.md) and [OpenAiSupport](OpenAiSupport.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `Usage`.** Prompt and completion tokens the provider reported for a call. The factory records these on the attempt and in the token ledger. `ProviderSupport.promptUsage` uses `Usage`.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. `ProviderSupport.chatModel` uses `ChatModel`.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `ProviderSupport.options` uses `ChatOptions`.

## Training

1. What is `ProviderSupport` responsible for?
2. Which methods does `ProviderSupport` expose?
3. Which classes implement `ProviderSupport`?

### Answers

1. Everything that differs from one model provider to the next: its chat model, the options and settings it takes, what its errors and headers say, where it publishes model limits, and how it names finish reasons.
2. `provider`, `chatModel`, `options`, `keys`, `requireServable`, `classify`, `contextFull`, `retryAfter`, `limitsSource`, `missingCapabilities`, `cutsLongPrompts`, `cachesByItself`, `promptUsage`, `finishReasons`, `count`.
3. `AnthropicSupport`, `ModelJarsSupport`, `OllamaSupport`, `OpenAiSupport`.
