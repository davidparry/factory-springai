# LinkTarget

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/LinkTarget.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/LinkTarget.java).

## The type

The first entry of a link's index work: which work and request the link answers, and who it was issued to. The index work is named after the hash of the link's token, so the token finds its request without a list of works.

Public surface:

- `LinkTarget(String work, String request, String holder)`

## Training

1. What is `LinkTarget` responsible for?
2. How is a `LinkTarget` constructed?
3. Which project types use `LinkTarget`?

### Answers

1. The first entry of a link's index work: which work and request the link answers, and who it was issued to.
2. `LinkTarget(String work, String request, String holder)`
3. [HumanDesk](HumanDesk.md) and [HumanLinks](HumanLinks.md).
