package com.davidparry.factory.adapter.tools;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.embabel.agent.api.annotation.LlmTool;
import com.embabel.agent.api.tool.ToolCallContext;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.design.ApplicationSurvey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TechnicalDesignDocument;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.HumanDecision;

/**
 * Read-only access to the calling run's blackboard, for an agent whose prompt left something out.
 * A pack opts in by listing the {@code board} tool. The run is the one the call's tool context
 * names, objects a run has hidden stay hidden, and results are cut like any other tool's.
 */
public final class BoardTools {

    public static final String ID = "board";

    public static final String WORK = "factory.work";

    static final Map<String, Class<?>> KINDS = kinds();

    private final AgentPlatform platform;

    private final JsonMapper json;

    public BoardTools(AgentPlatform platform, JsonMapper json) {
        this.platform = Objects.requireNonNull(platform, "platform");
        this.json = Objects.requireNonNull(json, "json");
    }

    private static Map<String, Class<?>> kinds() {
        Map<String, Class<?>> kinds = new LinkedHashMap<>();
        kinds.put("requirements", RequirementsDocument.class);
        kinds.put("components", ComponentDraft.class);
        kinds.put("risks", RiskList.class);
        kinds.put("task-plan", TaskPlan.class);
        kinds.put("survey", ApplicationSurvey.class);
        kinds.put("technical-design", TechnicalDesign.class);
        kinds.put("technical-design-document", TechnicalDesignDocument.class);
        kinds.put("decisions", HumanDecision.class);
        return Map.copyOf(kinds);
    }

    @LlmTool(description = "Return the newest object of one kind on this run's board: requirements, components, "
            + "risks, task-plan, survey, technical-design, technical-design-document or decisions.")
    public String boardLast(@LlmTool.Param(description = "The kind, for example requirements") String kind,
            ToolCallContext context) {
        AgentProcess process = process(context);
        if (process == null) {
            return "The board is not available to this call.";
        }
        Class<?> type = kind == null ? null : KINDS.get(kind.strip());
        if (type == null) {
            return "Kind '%s' is not on the board; the kinds are %s.".formatted(clip(kind), List.copyOf(
                    new java.util.TreeSet<>(KINDS.keySet())));
        }
        Object found = process.last(type);
        return found == null ? "The board has no %s yet.".formatted(kind.strip())
                : kind.strip() + ":\n" + this.json.writeValueAsString(found);
    }

    private AgentProcess process(ToolCallContext context) {
        Object work = context == null ? null : context.get(WORK);
        return work instanceof String id ? this.platform.getAgentProcess(id) : null;
    }

    private static String clip(String text) {
        String value = String.valueOf(text);
        return value.length() > 40 ? value.substring(0, 40) : value;
    }
}
