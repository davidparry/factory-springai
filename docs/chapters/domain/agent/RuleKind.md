# RuleKind

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/RuleKind.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/RuleKind.java).

## The type

How binding a profile rule is, strongest first. A hard constraint is enforced in code by the checks it names, so its text is never sent to a model; the other kinds are sent as instructions.

Public surface:

- `HARD_CONSTRAINT("Hard constraint")`: Enforced by the checks the rule names; not sent to the model.
- `REQUIRED_PROCEDURE("Required")`: A step the agent must take.
- `DEFAULT("Default")`: What the agent does unless the request says otherwise.
- `PREFERENCE("Preference")`: What the agent leans toward when nothing else decides.
- `String label()`: The word the rule is introduced with in the prompt, such as `Required`.
- `boolean rendered()`: Whether the rule's text is sent to the model; a hard constraint's is not.
- `boolean atLeast(RuleKind other)`: Whether a rule of this kind binds at least as strongly as one of `other`.

## Training

1. What is `RuleKind` responsible for?
2. Which methods does `RuleKind` expose?
3. What does the test `onlyAHardConstraintIsKeptFromTheModel` cover?

### Answers

1. How binding a profile rule is, strongest first.
2. `label`, `rendered`, `atLeast`.
3. `onlyAHardConstraintIsKeptFromTheModel` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/RuleKindTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/RuleKindTest.java) is the first test of `RuleKind`. It exercises the behavior named by that method: only a hard constraint is kept from the model. Other tests in that file: `theKindsBindStrongestFirst`.
