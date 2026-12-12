# DesignQuestions

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/DesignQuestions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/DesignQuestions.java).

## The type

A question about how to build a request, rather than what the product does. The readiness step writes the business requirements and leaves these for a later phase.

Package-private and protected members:

- `static boolean asks(String text)`: Whether `text` asks for a design choice this phase does not settle.

## Training

1. What is `DesignQuestions` responsible for?
2. Which package-private or protected methods does `DesignQuestions` declare?
3. Which project types use `DesignQuestions`?

### Answers

1. A question about how to build a request, rather than what the product does.
2. `asks`.
3. [ReadinessGuard](ReadinessGuard.md) and [SpecDocument](SpecDocument.md).
