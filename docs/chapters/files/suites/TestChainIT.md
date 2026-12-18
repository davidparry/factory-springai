# TestChainIT

Integration suite in `factory-app`, package `com.davidparry.factory.adapter.agent`. Source: [factory-app/src/integration/java/com/davidparry/factory/adapter/agent/TestChainIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/adapter/agent/TestChainIT.java).

## The suite

The test branch's calls on the spec server factory-app carries, on a Maven project of its own and with the mvn of this host: the facts before and after setup, both recipes, a feature file, a tagged unit test with its step definitions and a stub, and the runs before setup, after it and of the new tests, which `RedCheck` finds RED for the missing production code. The stub's constructor throws, so Cucumber cannot create the step definitions and reports its own exception, which wraps the stub's. Then the round an architecture review would send back: the first round is taken back, the second adds a method to the Pet record that is there and fails RED on it, the outline the review reads shows the method on Pet, and taking that round back leaves Pet as it was. Each step's output is the one its agent's scripted model gives in the factory's own tests. FakeSpecServer answers these calls everywhere else, so a recipe whose build does not run, or a report the factory cannot read, fails here and nowhere else.

Annotations: `@Timeout(value = 8, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `aMavenProjectWithoutTestsIsSetUpAndTheTestsWrittenForItFailForTheMissingCode`: A maven project without tests is set up and the tests written for it fail for the missing code.

## Training

1. What does `TestChainIT` prove?
2. Which tests does `TestChainIT` run?
3. How do you run `TestChainIT`?

### Answers

1. The test branch's calls on the spec server factory-app carries, on a Maven project of its own and with the mvn of this host: the facts before and after setup, both recipes, a feature file, a tagged unit test with its step definitions and a stub, and the runs before setup, after it and of the new tests, which `RedCheck` finds RED for the missing production code.
2. `aMavenProjectWithoutTestsIsSetUpAndTheTestsWrittenForItFailForTheMissingCode`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
