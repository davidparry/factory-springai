# RedTestsGuard

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/RedTestsGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/RedTestsGuard.java).

## The type

Checks the unit step's tests and stubs before anything is written. Each test file is a Java source under a test root of a unit the factory tests, within the spec server's size limit, written once, listing requirements this run wrote; each stub is a qualified class or interface that is not already a production type; each set of methods for a type that exists names a qualified type of a unit the factory tests that is not also a new stub, once, with at least one method; and every requirement has a unit test tagged `@Tag("REQ-...")`. Whether the type exists, and lacks the methods, the spec server decides when it adds them. Whatever run the agent put in its output is dropped, since only the factory's run counts. Output that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("red-tests-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `int MAX_BYTES = 128 * 1024`: The largest test source the spec server writes.
- `RedTestsGuard(Function<BoardView, List<SpecRequirement>> written)`: A guard that reads the requirements this run wrote through `written`.
- `Set<CheckId> checks()`
- `RedTests verify(RedTests output)`
- `RedTests verify(RedTests output, BoardView board)`

## Training

1. What is `RedTestsGuard` responsible for?
2. Which methods does `RedTestsGuard` expose?
3. What does the test `taggedTestsUnderTheTestSourcesWithNewStubsPassAndTheAgentsRunIsDropped` cover?

### Answers

1. Checks the unit step's tests and stubs before anything is written.
2. `checks`, `verify`.
3. `taggedTestsUnderTheTestSourcesWithNewStubsPassAndTheAgentsRunIsDropped` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/RedTestsGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/RedTestsGuardTest.java) is the first test of `RedTestsGuard`. It exercises the behavior named by that method: tagged tests under the test sources with new stubs pass and the agents run is dropped. Other tests in that file: `requirementsInACheckoutWithNoTestableUnitNeedNoTest`, `eachFileIsARelativeJavaSourceWithContentWrittenOnce`, `eachStubIsAQualifiedClassOrInterfaceWrittenOnce`, `methodsForATypeThatExistsNameAQualifiedTypeOnceThatIsNotAStubWithAtLeastOneMethod`, `filesAndStubsBelongToATestableUnitAndAFileUnderItsTestSources`, `everyIdIsOneThisRunWroteAndEveryRequirementHasATaggedTest`.
