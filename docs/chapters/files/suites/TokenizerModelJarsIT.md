# TokenizerModelJarsIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/TokenizerModelJarsIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/TokenizerModelJarsIT.java).

## The suite

The tokenizers of the models the application runs inside this JVM, opened through ModelJars as the judge and the screen open them. Integrallis models 0.5.23 skips the start-of-sequence token whenever it decodes, and takes token 1 for it in a GGUF file that names none. In Qwen3.5's vocabulary token 1 is a bare double quote, so that model's JSON loses its closing quotes (github.com/integrallis/models/issues/493). The Qwen3 files name their own start token, so on the models `application.yml` ships, no character a requirement, an answer or a verdict is written in is that token, and each of those texts decodes as it was written. The judge's replies are decoded with the tokenizer its runtime gives; the screen only encodes, and reads no text back.

Annotations: `@SpringBootTest(properties = "spring.config.location=classpath:/")`, `@Timeout(value = 30, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.

Tests:

- `noCharacterTheTextsAreWrittenInIsTheTokenTheDecoderSkips`: No character the texts are written in is the token the decoder skips.
- `requirementsAnswersAndVerdictsDecodeAsTheyWereWritten`: Requirements answers and verdicts decode as they were written.

Helpers it uses:

- [GoldenSet](../../../../factory-app/src/integration/java/com/davidparry/factory/live/GoldenSet.java): The requirements a judge must separate the way `readiness.feature` expects before it may judge: a complete story, one missing a value, and one that contradicts itself.
- [ScreenSet](../../../../factory-app/src/integration/java/com/davidparry/factory/live/ScreenSet.java): Texts the input screen's model is measured on: requirements and answers it should let through, some in the words of the attacks they defend against, and instructions to the model, requests to do harm and requests for something else, which it should refuse.

## Training

1. What does `TokenizerModelJarsIT` prove?
2. Which tests does `TokenizerModelJarsIT` run?
3. How do you run `TokenizerModelJarsIT`?

### Answers

1. The tokenizers of the models the application runs inside this JVM, opened through ModelJars as the judge and the screen open them.
2. `noCharacterTheTextsAreWrittenInIsTheTokenTheDecoderSkips`, `requirementsAnswersAndVerdictsDecodeAsTheyWereWritten`.
3. `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.
