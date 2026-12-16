# guardrails.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/guardrails.feature](../../../../factory-app/src/test/resources/features/guardrails.feature).

## The file

Every LLM call is bounded: which tools it may call, how often it must and may call them, how many tokens it may spend, how many times a malformed answer may be retried, and what its step's guard requires of an answer before it is kept.

Tags: `@phase2`.

Scenarios:

- a step that must call a tool but does not is a violation
- exceeding the per-tool cap returns an error the model can recover from
- a step that exceeds its token budget is stopped
- schema retries are bounded
- a numbered criterion that takes an id the requirements give other text is refused
- a risk that names no component or requirement is refused
- a survey that writes no narrative is refused

## Training

1. What behavior does `guardrails.feature` specify?
2. Which scenarios does `guardrails.feature` hold?
3. Which classes run its steps?

### Answers

1. Every LLM call is bounded: which tools it may call, how often it must and may call them, how many tokens it may spend, how many times a malformed answer may be retried, and what its step's guard requires of an answer before it is kept.
2. "a step that must call a tool but does not is a violation", "exceeding the per-tool cap returns an error the model can recover from", "a step that exceeds its token budget is stopped", "schema retries are bounded", "a numbered criterion that takes an id the requirements give other text is refused", "a risk that names no component or requirement is refused" and "a survey that writes no narrative is refused".
3. [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
