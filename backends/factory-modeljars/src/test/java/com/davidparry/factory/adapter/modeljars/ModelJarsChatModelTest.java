package com.davidparry.factory.adapter.modeljars;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import com.integrallis.models.api.SamplingOptions;
import com.integrallis.models.api.StopReason;
import com.integrallis.models.runtime.chat.ChatTemplate;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarDescriptor;
import org.modeljars.ModelJarException;
import org.modeljars.ModelJarRegistry;
import org.modeljars.ModelJarRuntime;
import org.modeljars.ModelLoadOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

import com.davidparry.factory.adapter.llm.FinishReasons;
import com.davidparry.factory.domain.agent.ReasonCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelJarsChatModelTest {

    static final String QWEN = "org.modeljars.huggingface:qwen.qwen3-1.7b-gguf.q8_0:3.0.0-q8_0.2";

    private static final String VERDICT = "{\"ready\":true}";

    private final FakeModel weights = new FakeModel();

    private final List<String> opened = new CopyOnWriteArrayList<>();

    private final AtomicInteger closed = new AtomicInteger();

    private final ExecutorService callers = Executors.newFixedThreadPool(3);

    @AfterEach
    void stopCallers() {
        this.callers.shutdownNow();
    }

    @Test
    void aModelOpensOnItsFirstCallWithItsWindowAndAnswersTheCallsAfter() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        ChatResponse first = model.call(prompt(options()));
        ChatResponse second = model.call(prompt(options()));

        assertThat(this.opened).containsExactly(QWEN + "@16384");
        assertThat(second.getResult().getOutput().getText()).isEqualTo(VERDICT);
        assertThat(first.getResult().getMetadata().getFinishReason()).isEqualTo("STOP");
        assertThat(first.getMetadata().getModel()).isEqualTo(QWEN);
        assertThat(first.getMetadata().getUsage().getPromptTokens()).isPositive();
        assertThat(this.weights.sampling).allSatisfy(sampling -> {
            assertThat(sampling.maxTokens()).isEqualTo(64);
            assertThat(sampling.temperature()).isZero();
        });
    }

    @Test
    void anotherWindowOpensTheModelAgain() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        model.call(prompt(options()));
        model.call(prompt(options().numCtx(8192)));

        assertThat(this.opened).containsExactly(QWEN + "@16384", QWEN + "@8192");
    }

    @Test
    void thinkPicksTheTemplatesFormWithOrWithoutTheThinkingBlock() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML, 1);

        model.call(prompt(options().think(false)));
        model.call(prompt(options().think(true)));
        model.call(prompt(options()));

        assertThat(this.weights.prompts.get(0)).as("the empty block closes before the reply")
            .endsWith("<|im_start|>assistant\n<think>\n\n</think>\n\n");
        assertThat(this.weights.prompts.get(1)).endsWith("<|im_start|>assistant\n");
        assertThat(this.weights.prompts.get(2)).as("unset keeps the qualified template")
            .isEqualTo(this.weights.prompts.get(1));
    }

    @Test
    void aReplyThatThinksFirstIsAnsweredWithoutItsThinking() {
        this.weights.replying("<think>\nEvery criterion is testable.\n</think>\n\n" + VERDICT, StopReason.EOS);

        ChatResponse response = model(ChatTemplate.CHATML, 1).call(prompt(options().think(true)));

        assertThat(response.getResult().getOutput().getText()).isEqualTo(VERDICT);
        assertThat(response.getResult().getMetadata().getFinishReason()).isEqualTo("STOP");
        assertThat(response.getMetadata().getModel()).isEqualTo(QWEN);
    }

    @Test
    void aReplyInATemplateWithoutThinkingIsLeftAsItIs() {
        String quoting = "{\"rationale\":\"a model may write </think> in its answer\"}";
        this.weights.replying(quoting, StopReason.EOS);

        assertThat(model(ChatTemplate.CHATML_NO_THINK, 1).call(prompt(options())).getResult().getOutput().getText())
            .isEqualTo(quoting);
    }

    @Test
    void aReplyCutOffWhileThinkingKeepsItsThinkingAndEndsAtTheLimit() {
        this.weights.replying("<think>\nStill weighing AC-2", StopReason.MAX_TOKENS);

        ChatResponse response = model(ChatTemplate.CHATML, 1).call(prompt(options().think(true)));

        assertThat(response.getResult().getOutput().getText()).isEqualTo("<think>\nStill weighing AC-2");
        assertThat(response.getResult().getMetadata().getFinishReason()).isEqualTo("LENGTH");
    }

    @Test
    void aReplyEndsNormallyWhenTheModelStopsAndIsTruncatedAtTheLimit() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        this.weights.replying(VERDICT, StopReason.EOS);
        assertThat(FinishReasons.check(model.call(prompt(options())).getResult().getMetadata())).isEmpty();
        this.weights.replying("{\"ready\":tr", StopReason.MAX_TOKENS);
        assertThat(FinishReasons.check(model.call(prompt(options())).getResult().getMetadata())).get()
            .satisfies(failure -> assertThat(failure.is(ReasonCode.OUTPUT_TRUNCATED)).isTrue());
        this.weights.replying("REQ-1 REQ-1 REQ-1", StopReason.REPETITION_LOOP);
        assertThat(FinishReasons.check(model.call(prompt(options())).getResult().getMetadata())).get()
            .satisfies(failure -> assertThat(failure.is(ReasonCode.UNEXPECTED_FINISH)).isTrue());
    }

    @Test
    void thinkOnATemplateWithoutBothFormsIsRefused() {
        ModelJarsChatModel model = model(ChatTemplate.LLAMA3, 1);

        assertThatIllegalStateException().isThrownBy(() -> model.call(prompt(options().think(false))))
            .withMessage("think is false, but '%s' was qualified with chat template llama3, which has no forms with "
                    + "and without its thinking block to switch between; leave think unset", QWEN);
        assertThatIllegalStateException().isThrownBy(() -> model.call(prompt(options().think(true))))
            .withMessageStartingWith("think is true");
        assertThat(model.call(prompt(options())).getResult().getOutput().getText()).isEqualTo(VERDICT);
    }

    @Test
    void theSeedStartsTheSampler() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        model.call(prompt(options().seed(7)));
        model.call(prompt(options()));

        assertThat(this.weights.sampling).extracting(SamplingOptions::seed).containsExactly(7L, null);
    }

    @Test
    void aRequestThatNamesNoModelOrWindowIsRefused() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        assertThatIllegalArgumentException().isThrownBy(() -> model.call(new Prompt("REQ-1")))
            .withMessageContaining("ModelJarsChatOptions")
            .withMessageContaining("num-ctx");
        assertThatIllegalArgumentException()
            .isThrownBy(() -> model.call(prompt(ModelJarsChatOptions.builder().model(QWEN))));
        assertThatIllegalArgumentException()
            .isThrownBy(() -> model.call(prompt(ModelJarsChatOptions.builder().numCtx(16384))));
        assertThat(this.opened).isEmpty();
    }

    @Test
    void callsOnOneModelTakeTurns() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        this.weights.holdingUntil(release);
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        List<Future<ChatResponse>> calls = IntStream.range(0, 3)
            .mapToObj(call -> this.callers.submit(() -> model.call(prompt(options()))))
            .toList();
        await().atMost(Duration.ofSeconds(10)).until(() -> this.weights.running.get() == 1);
        await().during(Duration.ofMillis(300)).atMost(Duration.ofSeconds(2))
            .until(() -> this.weights.running.get() == 1);
        release.countDown();

        for (Future<ChatResponse> call : calls) {
            assertThat(call.get().getResult().getOutput().getText()).isEqualTo(VERDICT);
        }
        assertThat(this.weights.mostAtOnce).hasValue(1);
        assertThat(this.opened).hasSize(1);
    }

    @Test
    void moreCallsPerModelAnswerTogether() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        this.weights.holdingUntil(release);
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 2);

        List<Future<ChatResponse>> calls = IntStream.range(0, 2)
            .mapToObj(call -> this.callers.submit(() -> model.call(prompt(options()))))
            .toList();
        await().atMost(Duration.ofSeconds(10)).until(() -> this.weights.running.get() == 2);
        release.countDown();

        for (Future<ChatResponse> call : calls) {
            assertThat(call.get().getResult().getOutput().getText()).isEqualTo(VERDICT);
        }
        assertThat(this.weights.mostAtOnce).hasValue(2);
    }

    @Test
    void aCallInterruptedWhileWaitingForItsTurnGivesUp() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);

        Thread.currentThread().interrupt();
        assertThatIllegalStateException().isThrownBy(() -> model.call(prompt(options())))
            .withMessage("Interrupted while waiting for a turn on " + QWEN);

        assertThat(Thread.interrupted()).as("the interrupt is kept for the caller").isTrue();
        assertThat(this.opened).isEmpty();
    }

    @Test
    void aFailedOpenIsTriedAgainOnTheNextCall() {
        AtomicInteger attempts = new AtomicInteger();
        ModelJarsChatModel model = new ModelJarsChatModel((coordinate, window) -> {
            if (attempts.incrementAndGet() == 1) {
                throw new ModelJarException("Unable to download https://huggingface.co/Qwen/Qwen3-1.7B-GGUF");
            }
            return opened(ChatTemplate.CHATML_NO_THINK, this.closed::incrementAndGet);
        }, ObservationRegistry.NOOP, 1);

        assertThatThrownBy(() -> model.call(prompt(options()))).isInstanceOf(ModelJarException.class);

        assertThat(model.call(prompt(options())).getResult().getOutput().getText()).isEqualTo(VERDICT);
        assertThat(attempts).hasValue(2);
    }

    @Test
    void closingClosesEveryOpenModelOnceAndRefusesLaterCalls() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);
        model.call(prompt(options()));
        model.call(prompt(options().numCtx(8192)));

        model.close();
        model.close();

        assertThat(this.closed).hasValue(2);
        assertThatIllegalStateException().isThrownBy(() -> model.call(prompt(options())))
            .withMessage("modeljars has shut down, so " + QWEN + " cannot be opened");
        assertThatIllegalStateException().isThrownBy(() -> model.call(prompt(options().numCtx(4096))));
        assertThat(this.opened).hasSize(2);
    }

    @Test
    void aModelStillAnsweringAtShutdownIsLeftOpenAndFinishesItsCall() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        this.weights.holdingUntil(release);
        ModelJarsChatModel model = model(ChatTemplate.CHATML_NO_THINK, 1);
        Future<ChatResponse> call = this.callers.submit(() -> model.call(prompt(options())));
        await().atMost(Duration.ofSeconds(10)).until(() -> this.weights.running.get() == 1);

        model.close();
        release.countDown();

        assertThat(call.get().getResult().getOutput().getText()).isEqualTo(VERDICT);
        assertThat(this.closed).as("closing under a running call would free its memory").hasValue(0);
    }

    @Test
    void aModelThatFailsToCloseLeavesTheOthersToClose() {
        ModelJarsChatModel model = new ModelJarsChatModel((coordinate, window) -> opened(ChatTemplate.CHATML_NO_THINK,
                window == 8192 ? () -> {
                    throw new IllegalStateException("pipeline already closed");
                } : this.closed::incrementAndGet), ObservationRegistry.NOOP, 1);
        model.call(prompt(options().numCtx(8192)));
        model.call(prompt(options()));

        model.close();

        assertThat(this.closed).hasValue(1);
    }

    @Test
    void itsOwnOptionsCarryTheWindowSeedAndThinkThroughChatClient() {
        ModelJarsChatModel model = model(ChatTemplate.CHATML, 1);

        String answer = ChatClient.create(model).prompt().user("REQ-1").options(options().seed(3).think(false)).call()
            .content();

        assertThat(answer).isEqualTo(VERDICT);
        assertThat(model.getOptions()).isEqualTo(ModelJarsChatOptions.builder().build());
        assertThat(this.opened).containsExactly(QWEN + "@16384");
        assertThat(this.weights.prompts.getFirst()).endsWith("<think>\n\n</think>\n\n");
        assertThat(this.weights.sampling.getFirst().seed()).isEqualTo(3L);
    }

    @Test
    void anOpenRuntimeGivesItsModelTemplateAndCapabilitiesAndClosesItself() {
        ModelJarDescriptor marker = ModelJarRegistry.fromClasspath().resolve(ModelJar.of(QWEN)).orElseThrow();
        ModelJarRuntime runtime = mock(ModelJarRuntime.class);
        when(runtime.model()).thenReturn(this.weights);
        when(runtime.chatTemplate()).thenReturn(ChatTemplate.CHATML_NO_THINK);
        when(runtime.descriptor()).thenReturn(marker);

        ModelJarsChatModel.Opened opened = ModelJarsChatModel.Opened.of(runtime);

        assertThat(opened.model()).isSameAs(this.weights);
        assertThat(opened.template()).isEqualTo(ChatTemplate.CHATML_NO_THINK);
        assertThat(opened.capabilities()).contains("chat", "tool-calling");
        assertThat(opened.resources()).isSameAs(runtime);
    }

    @Test
    void modelJarsOpensTheMarkerItsCoordinateNamesWithTheWindowAsItsLongestContext() {
        ModelJarRuntime runtime = mock(ModelJarRuntime.class);
        when(runtime.model()).thenReturn(this.weights);
        when(runtime.chatTemplate()).thenReturn(ChatTemplate.CHATML);
        when(runtime.descriptor()).thenReturn(ModelJarRegistry.fromClasspath().resolve(ModelJar.of(QWEN)).orElseThrow());
        List<ModelJar> jars = new ArrayList<>();
        List<ModelLoadOptions> loads = new ArrayList<>();

        ModelJarsChatModel.Opened opened = ModelJarsChatModel.opening((jar, options) -> {
            jars.add(jar);
            loads.add(options);
            return runtime;
        }).open(QWEN, 4096);

        assertThat(jars).containsExactly(ModelJar.of(QWEN));
        assertThat(loads).extracting(ModelLoadOptions::maxContextLength).containsExactly(4096);
        assertThat(opened.resources()).isSameAs(runtime);
    }

    @Test
    void modelJarsRefusesToOpenWhatThisJvmCannotRun() {
        assertThatThrownBy(() -> ModelJarsChatModel.MODELJARS.open("org.modeljars.huggingface:no-such-model:1.0.0",
                4096))
            .isInstanceOf(ModelJarException.class);
    }

    private ModelJarsChatModel model(ChatTemplate qualified, int callsPerModel) {
        return new ModelJarsChatModel((coordinate, window) -> {
            this.opened.add(coordinate + "@" + window);
            return opened(qualified, this.closed::incrementAndGet);
        }, ObservationRegistry.NOOP, callsPerModel);
    }

    private ModelJarsChatModel.Opened opened(ChatTemplate qualified, AutoCloseable resources) {
        return new ModelJarsChatModel.Opened(this.weights, qualified, Set.of("chat", "text-generation"), resources);
    }

    static ModelJarsChatOptions.Builder options() {
        return ModelJarsChatOptions.builder().model(QWEN).numCtx(16384).maxTokens(64).temperature(0.0);
    }

    private static Prompt prompt(ModelJarsChatOptions.Builder options) {
        return new Prompt(List.of(new SystemMessage("Judge the story."), new UserMessage("REQ-1")), options.build());
    }
}
