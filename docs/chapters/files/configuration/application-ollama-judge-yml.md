# application-ollama-judge.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-ollama-judge.yml](../../../../factory-app/src/main/resources/application-ollama-judge.yml).

## The file

The judge on Ollama instead of inside the JVM: qwen3:8b-q4\_K\_M, Ollama's build of the model the in-JVM judge runs, which passed the golden set on Ollama too (ReviewOllamaIT). It needs Ollama running with that model pulled, and no JVM flags, because it keeps the screen on its phrases too. Add the profile to the others, for example --spring.profiles.active=local,ollama-judge. A jar built with -Dwithout-modeljars needs it. The tests in factory-app read it through src/test/resources/config/application.yml, because they script the Ollama judge.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.screen`: bound to [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md).
- `factory.models`: bound to [ModelsProperties](../../config/ModelsProperties.md).

## Training

1. What is `application-ollama-judge.yml` for?
2. Which settings does `application-ollama-judge.yml` set?
3. Which tests run with the `ollama-judge` profile?

### Answers

1. The judge on Ollama instead of inside the JVM: qwen3:8b-q4\_K\_M, Ollama's build of the model the in-JVM judge runs, which passed the golden set on Ollama too (ReviewOllamaIT).
2. `factory.screen`, `factory.models`.
3. [ChuckSmokeE2EIT](../suites/ChuckSmokeE2EIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [ConfiguredJudgeTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredJudgeTest.java) and [PackagedJarIT](../suites/PackagedJarIT.md) name it.
