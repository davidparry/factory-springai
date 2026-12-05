# ModelLimitsVerifier

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifier.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifier.java).

## The type

Checks each model's profile against what its provider reports, on the model's first call and from the health endpoint, never during startup: the application has to start whether or not Ollama is running. Every model in any agent's list is checked, fallbacks included.

Public surface:

- `ModelLimitsVerifier(GuardedChatClientFactory models, Providers providers, List<ModelLimitsSource> declared, boolean enabled, Clock clock, Duration recheckAfter, ModelLimitsListener listener, FailureClassifier classifier)`: Each provider's own source is asked unless one of `declared` answers for that provider; of two declared for one provider, the later is asked.
- `void requireUsable(ResolvedModel model)`: Refuses the call when the model is disabled; otherwise returns at once after the first check.
- `void requireUsable(ModelRole role)`: `requireUsable(ResolvedModel)` for the category's default model.
- `RoleLimits check(ModelRole role)`: The check of the category's default model.
- `List<RoleLimits> checkAll()`: The checks of every model any agent may run on: category defaults, agent overrides and fallbacks.
- `RoleLimits check(ResolvedModel model)`: The check of `model`, asked of its provider on the first call; an unverified or missing model is asked again once `recheckAfter` has passed.

Nested enum `ModelLimitsVerifier.Status`: What one check of a model found.

- `VERIFIED`: The provider agrees with the profile.
- `MISMATCH`: They differ in a way the budget survives; logged and counted.
- `DISABLED`: The profile claims more than the model has, the name is an alias, or the build is not the one the profile pins; calls on the model are refused.
- `UNVERIFIED`: The provider could not be asked; the profile is trusted until the next check.
- `MISSING`: The provider has no model by that name, so its calls fail until it is pulled or renamed.
- `PROFILE_ONLY`: The provider publishes no limits, so the profile is all there is.
- `SKIPPED`: Verification is switched off.

Nested record `ModelLimitsVerifier.RoleLimits`: The check of `model`, resolved for `role`: its `status` and the `detail` behind it.

- `RoleLimits(ModelRole role, String model, Status status, String detail)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ModelLimitsVerifier uses `Logger` in this file.

## Training

1. What is `ModelLimitsVerifier` responsible for?
2. Which methods does `ModelLimitsVerifier` expose?
3. What does the test `agreesWhenTheProviderServesWhatTheProfileClaims` cover?

### Answers

1. Checks each model's profile against what its provider reports, on the model's first call and from the health endpoint, never during startup: the application has to start whether or not Ollama is running.
2. `requireUsable`, `check`, `checkAll`.
3. `agreesWhenTheProviderServesWhatTheProfileClaims` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifierTest.java): A provider that serves the window the profile claims and the build it pins verifies the model, and the listener hears no mismatch. Other tests in that file: `disablesARoleWhoseProfileClaimsMoreThanTheModelHas`, `anOutputLimitBelowTheProfileDisablesTooAndSmallerGapsOnlyWarn`, `aBuildOtherThanTheOneItsProfilePinsDisablesTheModel`, `aPinnedBuildTheProviderDoesNotConfirmIsDisabled`, `anAliasTheProviderResolvesToAnotherIdIsDisabled`, `missingCapabilitiesAreNotedNotDisabled`, `anUnreachableProviderLeavesTheRoleUsableAndIsAskedAgainLater`, `aModelTheProviderHasNotPulledIsMissingStaysUsableAndIsAskedAgainLater`, `aSlowProviderHoldsUpOnlyTheCallsOnItsOwnModel`, `aQuestionThatBlowsUpIsForgottenSoTheNextCallerAsksAgain`, `aCallerWaitingOnAQuestionThatBlowsUpAsksAgainItself`, `twoCallersRecheckingAtOnceShareOneQuestion`, `aProviderThatPublishesNothingForTheModelLeavesTheProfile`, `aLargerOutputLimitIsNotedAndAModelProfiledWithoutThinkingNeedsNoThinkingCapability`, `theLaterOfTwoSourcesForOneProviderIsAsked`, `aProviderWithoutASourceTrustsTheProfileAndOffMeansSkipped`, `healthIsOutOfServiceOnlyWhenARoleIsDisabled`, `aDisabledFallbackIsRefusedOnItsOwnAndLeavesHealthUp`, `anAgentPinningASmallerWindowIsCheckedApartFromTheCategory`, `checkAllCoversEveryModelAnAgentMayRunOn`, `ollamaReadsTheArchitecturesContextLengthAndCapabilities`, `ollamaWithoutCapabilitiesOrAUsableDigestReportsNone`, `anthropicReadsTheModelsApi`, `aProviderThatCanAskItsApiIsTheSourceNobodyHadToDeclare`.
