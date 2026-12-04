package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.prompt.PromptContribution;
import com.embabel.common.ai.prompt.PromptContributor;
import com.embabel.common.textio.template.TemplateRenderer;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.ModelRole;

/**
 * What one {@code agents/<pack>/agent.md} says of its agent beyond the prompt, which is the
 * Jinja template {@code prompts/<id>.jinja} and, when the pack has one, the system template
 * {@code prompts/<id>.system.jinja}: the model category it runs on, the text it reads for the
 * input screen, its tools, what it reads from long-term memory and the rules that hold a run for a
 * person.
 *
 * @param scope the kind of text the agent reads, for the screen's off-task question; blank when none
 * @param tools the tool groups it may call, {@code board} or an MCP server's tool names
 * @param toolMinimums the calls a reply needs of each tool before it is trusted
 * @param longTerm what it reads from long-term memory, or {@code null} when it reads none
 * @param directory the pack's directory on the classpath, such as {@code agents/readiness/}
 * @param systemPrompt whether the pack has a system template
 */
public record AgentPack(AgentId id, ModelRole role, String scope, List<String> tools,
        Map<String, Integer> toolMinimums, LongTermReference longTerm, HumanRules human, String directory,
        boolean systemPrompt) {

    /** An empty contribution in Embabel's current-date role, which takes the place of the date. */
    private static final PromptContributor NO_DATE = PromptContributor.fixed("", PromptContribution.CURRENT_DATE_ROLE);

    public AgentPack {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(role, "role");
        scope = scope == null ? "" : scope.strip();
        tools = tools == null ? List.of() : List.copyOf(tools);
        toolMinimums = toolMinimums == null ? Map.of() : Map.copyOf(toolMinimums);
        human = human == null ? HumanRules.none() : human;
        Objects.requireNonNull(directory, "directory");
    }

    /** The Jinja template the agent's message is rendered from, under {@code prompts/}. */
    public String template() {
        return this.id.value();
    }

    /**
     * A prompt runner for the agent's step in {@code context}, on its role and under its id. Embabel
     * puts the current date at the head of every prompt; on the {@link ModelRole#DECISION} role the
     * date is left out, so the judge, at temperature zero, is sent the same prompt for the same
     * requirements on any day.
     */
    public PromptRunner runner(OperationContext context) {
        List<PromptContributor> date = this.role == ModelRole.DECISION ? List.of(NO_DATE) : List.of();
        return context.promptRunner(LlmOptions.withLlmForRole(this.id.value()), Set.of(), List.of(), date, List.of(),
                false).withId(this.id.value());
    }

    /** The Jinja template the agent's system prompt is rendered from, under {@code prompts/}, when it has one. */
    public Optional<String> systemTemplate() {
        return this.systemPrompt ? Optional.of(this.id.value() + ".system") : Optional.empty();
    }

    /**
     * {@code runner} with the system template rendered from {@code model} as its system prompt, or
     * {@code runner} itself when the pack has none. Embabel sends the system prompt in one system
     * message with the step's other prompt contributors and the reply's format, ahead of the
     * message.
     */
    public PromptRunner withSystemPrompt(PromptRunner runner, TemplateRenderer templates, Map<String, ?> model) {
        return systemTemplate().map(template -> runner.withSystemPrompt(templates.renderLoadedTemplate(template, model)))
                .orElse(runner);
    }

    /** What it reads from long-term memory, when its pack has a {@code long-term} block. */
    public Optional<LongTermReference> memory() {
        return Optional.ofNullable(this.longTerm);
    }
}
