# factory-modeljars

Maven module `com.davidparry:factory-modeljars`, packaged as a jar. Source: [backends/factory-modeljars/pom.xml](../../../backends/factory-modeljars/pom.xml).

## The module

The modeljars model provider: GGUF models run inside the JVM, named by their marker's Maven coordinate.

modeljars resolves a model from its marker JAR, which carries no weights: it names the GGUF file on Hugging Face, pins its SHA-256 and records the chat templates the model was qualified with. The weights download into ~/.modeljars/cache on a model's first call. A model needs its marker on the classpath and a profile in models/profiles.yml whose digest is the marker's, so each marker below is a model this module can run. The JVM needs the Vector API and native access: add-modules=jdk.incubator.vector and enable-native-access=ALL-UNNAMED.

Parent: [factory-backends](factory-backends.md).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `org.modeljars:modeljars`, `com.integrallis:models-spring-ai`, `com.integrallis:models-decisions`, `org.modeljars.huggingface:unsloth.qwen3.5-4b-gguf.q4_k_m` (runtime), `org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m` (runtime), `org.modeljars.huggingface:qwen.qwen3-1.7b-gguf.q8_0` (runtime) and `org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0` (runtime).

Packages:

- [`com.davidparry.factory.adapter.modeljars`](../adapter/modeljars/ChatTemplates.md), in Adapter: ModelJars: 12 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-modeljars/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [ModelJarsModule](../adapter/modeljars/ModelJarsModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-modeljars/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [ModelJarsAutoConfiguration](../adapter/modeljars/ModelJarsAutoConfiguration.md) and [ModelJarsScreenAutoConfiguration](../adapter/modeljars/ModelJarsScreenAutoConfiguration.md), each an auto-configuration.

Test sources: 15 files under `src/test/java` and 0 under `src/integration/java`.

## Training

1. What does the `factory-modeljars` module hold?
2. Which project modules does `factory-modeljars` use?
3. How does `factory-modeljars` register its classes?

### Answers

1. The modeljars model provider: GGUF models run inside the JVM, named by their marker's Maven coordinate.
2. `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `ModelJarsModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `ModelJarsAutoConfiguration`, `ModelJarsScreenAutoConfiguration`.
