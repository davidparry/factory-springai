# ChatTemplates

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ChatTemplates.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ChatTemplates.java).

## The type

A chat template's forms with and without the thinking block. ModelJars opens a model on the template of one of the qualifications it ships for it; when that template has both forms, `think` picks between them.

Package-private and protected members:

- `String NO_THINK = "-no-think"`: What a template's id ends with in its form that closes an empty thinking block before the reply.
- `static Optional<ChatTemplate> forThink(ChatTemplate qualified, Boolean think)`: The qualified template when `think` is unset, otherwise its form with or without the thinking block; empty when the template cannot switch.
- `static boolean switchable(ChatTemplate template)`: Whether the template has a form with the thinking block and one without, so `think` can switch.
- `static boolean mayThink(ChatTemplate template)`: Whether a reply in the template may open with a thinking block, which the answer then follows.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Integrallis models.** The engine under ModelJars. It runs a GGUF model on the CPU through the JDK's Vector API, which is why the JVM needs --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED. ModelsSpringAiChatModel serves an open model as a Spring AI ChatModel, with a ChatTemplate that formats the prompt and SamplingOptions that set its sampler. Its decisions API asks a model multiple-choice questions, each a Choice of labels with what each covers, and reads the answer as a Verdict: the probability of each label from the model's next-token logits, with nothing generated. ChatTemplates uses `ChatTemplate` in this file.

## Training

1. What is `ChatTemplates` responsible for?
2. Which package-private or protected methods does `ChatTemplates` declare?
3. What does the test `thinkPicksTheFormWithOrWithoutTheThinkingBlock` cover?

### Answers

1. A chat template's forms with and without the thinking block.
2. `forThink`, `switchable`, `mayThink`.
3. `thinkPicksTheFormWithOrWithoutTheThinkingBlock` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ChatTemplatesTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ChatTemplatesTest.java) is the first test of `ChatTemplates`. It exercises the behavior named by that method: think picks the form with or without the thinking block. Other tests in that file: `aTemplateWithOneFormCannotSwitch`, `onlyAFormWithoutThinkingAnswersStraightAway`.
