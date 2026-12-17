# ProfileCompiler

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ProfileCompiler.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ProfileCompiler.java).

## The type

Settles the factory's default rules and the overlays laid on them into one `CompiledProfile`. An overlay adds rules and replaces a default or a preference with its own. It may restate a hard constraint or a required procedure only as strongly: the same kind or a stronger one, for at least the same agents, naming at least the same checks. Every rule that conflicts, a rule written twice in one file included, is named in one failure, so startup stops on all of them at once. Nothing is read here; the compiler is given the sources.

Public surface:

- `CompiledProfile compile(ProfileSource defaults, List<ProfileSource> overlays)`: `defaults` with each of `overlays` laid on it, in order.

## Training

1. What is `ProfileCompiler` responsible for?
2. Which methods does `ProfileCompiler` expose?
3. What does the test `theDefaultsAloneAreSettledStrongestKindFirstAndByIdWithinAKind` cover?

### Answers

1. Settles the factory's default rules and the overlays laid on them into one `CompiledProfile`.
2. `compile`.
3. `theDefaultsAloneAreSettledStrongestKindFirstAndByIdWithinAKind` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileCompilerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileCompilerTest.java) is the first test of `ProfileCompiler`. It exercises the behavior named by that method: the defaults alone are settled strongest kind first and by id within a kind. Other tests in that file: `theSameRulesGiveTheSameRevisionWhateverOrderTheyWereWrittenIn`, `anOverlayAddsRulesAndReplacesADefaultOrAPreferenceWithItsOwn`, `anOverlayMayRestateAMustRuleAsStronglyOrMoreStrongly`, `everyRuleThatWeakensAMustRuleOrIsWrittenTwiceIsNamedInOneFailure`, `aMustRuleAnOverlayAddedIsKeptByTheOverlaysAfterIt`, `theCompilerIsGivenItsSources`.
