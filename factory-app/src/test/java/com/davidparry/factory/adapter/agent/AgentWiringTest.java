package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.LlmOptions;

import com.davidparry.factory.adapter.llm.ModelCatalog;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelServices;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;

import static com.davidparry.factory.testsupport.PassReplies.application;
import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.NEEDS;
import static com.davidparry.factory.testsupport.PassReplies.PLAN;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REPORT;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static com.davidparry.factory.testsupport.PassReplies.technical;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that each step of a pass, on the configuration the application ships with the judge on
 * Ollama, reaches its configured provider with its prompt and options, by reading the prompt the
 * model actually received.
 */
@SpringBootTest
@Import(ScriptedModels.class)
class AgentWiringTest {

    @Autowired
    private Runs runs;

    @Autowired
    private ModelCatalog catalog;

    @Autowired
    private ModelServices models;

    @Autowired
    private ScriptedModels.Scripts scripts;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel anthropic;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel ollama;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void theReadinessStepIsTheLocalJudgeWithItsPrompt() {
        this.ollama.respondsWith(NEEDS);

        RunState state = this.runs.start(RunRequest.of(work()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.WAITING);
        ChatOptions options = this.ollama.lastPrompt().getOptions();
        assertThat(options.getModel()).isEqualTo("qwen3:8b-q4_K_M");
        assertThat(options.getTemperature()).as("a judge must be reproducible").isZero();
        assertThat(this.ollama.lastPrompt().getContents()).contains("You are the readiness judge")
                .contains("AC-1: the charge is in EUR.");
        assertThat(this.anthropic.callCount()).as("design's model is not touched by a readiness call").isZero();
    }

    @Test
    void theDesignStepsUseClaudeWithTheirOwnPrompts() {
        this.ollama.respondsWith(READY).respondsWith(REPORT);
        this.anthropic.respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());

        RunState state = this.runs.start(RunRequest.of(work()).at(application()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.COMPLETED);
        List<Prompt> design = this.anthropic.recordedPrompts();
        assertThat(design).hasSize(4);
        assertThat(design.get(0).getContents()).contains("You extract the components");
        ChatOptions options = design.get(0).getOptions();
        assertThat(options.getModel()).isEqualTo("claude-sonnet-5-5");
        assertThat(options.getTemperature()).as("Sonnet 5.5 answers 400 to any sampling parameter").isNull();
        assertThat(options.getTopP()).isNull();
        assertThat(options.getTopK()).isNull();
        assertThat(options.getMaxTokens()).as("thinking needs room beyond the answer").isEqualTo(16000);
        assertThat(this.ollama.recordedPrompts()).as("readiness, then traceability").hasSize(2);
    }

    /**
     * The scripted models take the options their real provider's model is called with, so the
     * provider's own fields, such as Anthropic's cache options and Ollama's keep-alive, reach them.
     */
    @Test
    void designCachesItsConversationOnClaudeAndTheJudgesModelStaysLoaded() {
        this.ollama.respondsWith(READY).respondsWith(REPORT);
        this.anthropic.respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN);

        this.runs.start(RunRequest.of(work()), REQUIREMENTS);

        AnthropicCacheOptions cache = ((AnthropicChatOptions) this.anthropic.lastPrompt().getOptions())
                .getCacheOptions();
        assertThat(cache.getStrategy()).as("factory.models.design.prompt-cache")
                .isEqualTo(AnthropicCacheStrategy.CONVERSATION_HISTORY);
        assertThat(((OllamaChatOptions) this.ollama.lastPrompt().getOptions()).getKeepAlive())
                .as("spring.ai.ollama.chat.keep-alive").isEqualTo("30m");
    }

    @Test
    void anOllamaModelThinksOnlyWhereItsOwnSettingsSaySo() {
        this.ollama.respondsWith(NEEDS);

        this.runs.start(RunRequest.of(work()), REQUIREMENTS);

        assertThat(((OllamaChatOptions) this.ollama.lastPrompt().getOptions()).getThinkOption())
                .as("the judge's think: true").isEqualTo(ThinkOption.ThinkBoolean.ENABLED);
        SpringAiLlmService unset = (SpringAiLlmService) this.models
                .service(ModelSettings.of(ModelProvider.OLLAMA, "qwen3.6:35b-a3b-coding-mtp-q4_K_M"));
        assertThat(((OllamaChatOptions) unset.getOptionsConverter().convertOptions(new LlmOptions(), unset.getName()))
                .getThinkOption()).as("spring.ai.ollama.chat.think").isEqualTo(ThinkOption.ThinkBoolean.DISABLED);
    }

    @Test
    void designStepsFallBackToTheConfiguredLocalModelAndTheJudgeHasNone() {
        assertThat(this.catalog.candidates(AgentId.DESIGN_COMPONENTS.value(), ModelRole.DESIGN))
                .extracting(ModelSettings::model)
                .containsExactly("claude-sonnet-5-5", "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        assertThat(this.catalog.candidates(AgentId.READINESS.value(), ModelRole.DECISION))
                .extracting(ModelSettings::model)
                .containsExactly("qwen3:8b-q4_K_M");
    }
}
