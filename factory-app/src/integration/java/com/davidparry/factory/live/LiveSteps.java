package com.davidparry.factory.live;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.embabel.agent.api.common.ExecutingOperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.common.textio.template.TemplateRenderer;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;

import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;

/**
 * One step of the factory pass outside a run, on its agent's models: the step's templates with the
 * values a run gives them, sent on the runner {@link AgentPack#runner} opens in an Embabel operation
 * context of its own, as {@code RoleStepModels} and {@code PassSteps} send a run's step. A live suite
 * checks what a model makes of the prompt, so the step's memory and tools, the checks against a
 * run's blackboard and the run's retries stay out of it.
 */
final class LiveSteps {

    private final ObjectProvider<ExecutingOperationContext> contexts;

    private final AgentPacks packs;

    private final TemplateRenderer templates;

    LiveSteps(ObjectProvider<ExecutingOperationContext> contexts, AgentPacks packs, TemplateRenderer templates) {
        this.contexts = Objects.requireNonNull(contexts, "contexts");
        this.packs = Objects.requireNonNull(packs, "packs");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    ReadinessVerdict review(String requirements) {
        return ask(AgentId.READINESS, ReadinessVerdict.class, requirements, null);
    }

    /** {@code agent}'s step on {@code requirements}, reading {@code draft} as the run's component draft. */
    <T> T ask(AgentId agent, Class<T> type, String requirements, @Nullable ComponentDraft draft) {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("requirements", requirements);
        model.put("answers", List.of());
        model.put("note", "");
        model.put("components", draft == null ? List.of() : draft.components().stream()
                .map(component -> Map.of("id", component.id(), "name", component.name(), "cites",
                        String.join(", ", component.requirementIds())))
                .toList());
        AgentPack pack = this.packs.pack(agent);
        PromptRunner runner = pack.runner(this.contexts.getObject());
        return pack.withSystemPrompt(runner, this.templates, model).rendering(pack.template()).createObject(type, model);
    }
}
