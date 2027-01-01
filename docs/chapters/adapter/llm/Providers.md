# Providers

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/Providers.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/Providers.java).

## The type

The `ProviderSupport` of each provider. Two supports for one provider fail startup, because which of them answered would depend on bean order, and so does a support that takes a key no layer can set, because the key it meant would be dropped.

Public surface:

- `Providers(List<? extends ProviderSupport> supports)`
- `ProviderSupport require(ModelProvider provider)`: The provider's support; fails naming the supported providers, and the module to package when one brings it.
- `Collection<ProviderSupport> all()`: Every support, in `ModelProvider` order.

## Training

1. What is `Providers` responsible for?
2. Which methods does `Providers` expose?
3. What does the test `eachProviderIsAnsweredByItsOwnSupportInProviderOrder` cover?

### Answers

1. The `ProviderSupport` of each provider.
2. `require`, `all`.
3. `eachProviderIsAnsweredByItsOwnSupportInProviderOrder` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ProvidersTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ProvidersTest.java) is the first test of `Providers`. It exercises the behavior named by that method: each provider is answered by its own support in provider order. Other tests in that file: `twoSupportsForOneProviderFailNamingBoth`, `aSupportTakingAKeyNoLayerSetsFails`, `aProviderWithoutASupportFailsNamingTheSupportedOnes`, `aProviderWhoseModuleIsNotPackagedNamesTheFlagThatPackagesIt`, `aSupportWithoutAChatModelStillReadsErrorsButOffersNoModelOrLimits`, `ollamaThinkFollowsTheResolvedModel`, `anOllamaModelProfiledWithoutNumCtxLeavesTheWindowToOllama`, `anAnthropicRoleWithEffortNeedsAModelThatListsIt`, `anthropicPublishesItsLimitsOnlyWithAChatModelToAsk`.
