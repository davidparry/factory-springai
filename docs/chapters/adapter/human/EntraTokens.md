# EntraTokens

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/EntraTokens.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/EntraTokens.java).

## The type

An Entra app's client-credentials tokens, one per scope, kept until a minute before they expire. The client secret is resolved by name at startup; neither it nor a token is ever logged.

Package-private and protected members:

- `String AUTHORITY = "https://login.microsoftonline.com"`
- `Optional<String> token(String scope)`: A token for `scope`; empty when Entra did not issue one.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. EntraTokens uses `JacksonException` in this file.

## Training

1. What is `EntraTokens` responsible for?
2. Which package-private or protected methods does `EntraTokens` declare?
3. What does the test `anInterruptedTokenRequestIssuesNoTokenAndKeepsTheThreadInterrupted` cover?

### Answers

1. An Entra app's client-credentials tokens, one per scope, kept until a minute before they expire.
2. `token`.
3. `anInterruptedTokenRequestIssuesNoTokenAndKeepsTheThreadInterrupted` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/EntraTokensTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/EntraTokensTest.java) is the first test of `EntraTokens`. It exercises the behavior named by that method: an interrupted token request issues no token and keeps the thread interrupted. Other tests in that file: `aHeldTokensStringLeavesOutItsValue`.
