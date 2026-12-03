package com.davidparry.factory.live;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.embabel.agent.api.common.Ai;
import com.embabel.common.ai.model.LlmOptions;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;

import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;

/**
 * One step of the factory pass outside a run, on its agent's models: the step's template with the
 * values a run gives it, sent through Embabel's {@link Ai} under the agent's role and id, as
 * {@code RoleStepModels} sends a run's step. A live suite checks what a model makes of the prompt,
 * so the step's memory and tools, the checks against a run's blackboard and the run's retries stay
 * out of it.
 */
final class LiveSteps {

    private final ObjectProvider<Ai> ais;

    private final AgentPacks packs;

    LiveSteps(ObjectProvider<Ai> ais, AgentPacks packs) {
        this.ais = Objects.requireNonNull(ais, "ais");
        this.packs = Objects.requireNonNull(packs, "packs");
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
        return this.ais.getObject()
                .withLlm(LlmOptions.withLlmForRole(agent.value()))
                .withId(agent.value())
                .rendering(this.packs.pack(agent).template())
                .createObject(type, model);
    }
}
