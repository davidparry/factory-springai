# AskEdit

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/AskEdit.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/AskEdit.java).

## The type

One ask being worked on inside a `CatalogEdit`: a working copy of the ask, the file its children land in, and the moves on its proposals that touch the derived requirements as well. `settle()` puts the working copy back.

Package-private and protected members:

- `CatalogEdit edit`
- `Requirement ask`
- `String file`
- `Proposal proposal(long number)`: The proposal numbered `number`, refused when the ask has none.
- `Long proposalStandingFor(String requirement)`: The number of the proposal `requirement` stands for, or null.
- `String accept(long number, Acceptance.By by)`: `by` accepts proposal `number`: the requirement standing for it takes its wording, or a new one is written under the next free id of the ask's file.
- `void withdraw(long number, Proposal.Status status, String reason)`: Reject or exclude proposal `number`; a requirement standing for it is no longer accepted.
- `void detach(long number, Proposal.Status status, String reason)`: The requirement proposal `number` names is gone or has left the ask: the proposal stops naming it, and its acceptance, when it is still in the catalog, no longer holds.
- `void answer(long number, String answer)`: Record the answer to question `number`; a blank answer leaves it open.
- `Asks.Readiness settle()`: Settle the working copy against its children and put it back.

## Training

1. What is `AskEdit` responsible for?
2. Which package-private or protected methods does `AskEdit` declare?
3. Which project types use `AskEdit`?

### Answers

1. One ask being worked on inside a `CatalogEdit`: a working copy of the ask, the file its children land in, and the moves on its proposals that touch the derived requirements as well.
2. `proposal`, `proposalStandingFor`, `accept`, `withdraw`, `detach`, `answer`, `settle`.
3. [SpecWrites](SpecWrites.md).
