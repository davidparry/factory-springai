# OllamaNoTruncation

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaNoTruncation.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaNoTruncation.java).

## The type

Adds `"truncate": false` to Ollama chat requests.

Public surface:

- `OllamaNoTruncation(JsonMapper mapper)`
- `ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. OllamaNoTruncation implements `ClientHttpRequestInterceptor`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `OllamaNoTruncation` constructor takes `JsonMapper`.

## Training

1. What is `OllamaNoTruncation` responsible for?
2. Which methods does `OllamaNoTruncation` expose?
3. What does the test `turnsTruncationOffOnChatRequestsAndFixesTheLength` cover?

### Answers

1. Adds `"truncate": false` to Ollama chat requests.
2. `intercept`.
3. `turnsTruncationOffOnChatRequestsAndFixesTheLength` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/OllamaNoTruncationTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/OllamaNoTruncationTest.java) is the first test of `OllamaNoTruncation`. It exercises the behavior named by that method: turns truncation off on chat requests and fixes the length. Other tests in that file: `leavesOtherRequestsAlone`, `aChatRequestThatAlreadyChoseKeepsItsBodyAndLength`, `leavesBodiesItDoesNotRecogniseAlone`.
