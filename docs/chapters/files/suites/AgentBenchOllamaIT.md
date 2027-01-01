# AgentBenchOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/AgentBenchOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/AgentBenchOllamaIT.java).

## The suite

The agent bench on the local Ollama runtime. Offline cases stay on the scripted gate; this suite runs every agent whose bench lists `ollama` and whose first model is Ollama.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `AgentBenchOllamaIT` prove?
2. Which tests does `AgentBenchOllamaIT` run?
3. How do you run `AgentBenchOllamaIT`?

### Answers

1. The agent bench on the local Ollama runtime.
2. None of its own.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
