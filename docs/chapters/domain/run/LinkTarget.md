# LinkTarget

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/LinkTarget.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/LinkTarget.java).

## The type

The first object in a link's index context: which work and request the link answers. The index context is named after the hash of the link's token, so the token finds its request without a list of works.

Public surface:

- `LinkTarget(String work, String request)`

## Training

1. What is `LinkTarget` responsible for?
2. How is a `LinkTarget` constructed?
3. Which project types use `LinkTarget`?

### Answers

1. The first object in a link's index context: which work and request the link answers.
2. `LinkTarget(String work, String request)`
3. [HumanDesk](../../adapter/pass/HumanDesk.md) and [HumanLinks](../../adapter/human/HumanLinks.md).
