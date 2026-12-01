package com.davidparry.factory.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.testsupport.ScriptedChatModel;

/**
 * Loads a workflow agent's case script into the scripted models, each turn on the provider the
 * agent it is for runs on: the agent under test's, or, for a turn that names another agent such as
 * the memory selector, that agent's. A case without a script gets one reply built from its
 * expectations.
 */
public final class CatalogScripts {

    private CatalogScripts() {
    }

    /** Resets {@code models} and loads {@code run}'s turns into them. */
    public static void load(AgentBenchRegistry registry, BenchEntry entry, AgentCase run,
            Map<ModelProvider, ScriptedChatModel> models) {
        models.values().forEach(ScriptedChatModel::reset);
        for (Turn turn : turns(entry, run)) {
            ModelProvider provider = registry.entry(new AgentId(turn.agent())).map(found -> found.model().provider())
                    .orElse(entry.model().provider());
            ScriptedChatModel model = models.get(provider);
            if (model == null) {
                throw new IllegalStateException(turn.agent() + " runs on " + provider
                        + ", which the scripted models do not stand in for");
            }
            if (turn.tool() != null) {
                model.respondsWithToolCall(turn.tool(), turn.text());
            }
            else {
                model.respondsWith(turn.text());
            }
        }
    }

    /** What the scripted models still hold: one entry per model with turns left. */
    public static List<String> leftovers(Map<ModelProvider, ScriptedChatModel> models) {
        List<String> left = new ArrayList<>();
        models.forEach((provider, model) -> {
            if (!model.isScriptExhausted()) {
                left.add(provider + " has turns left");
            }
        });
        return left;
    }

    /** {@code run}'s turns, or one reply that meets its expectations when it has no script. */
    static List<Turn> turns(BenchEntry entry, AgentCase run) {
        List<Turn> turns = new ArrayList<>();
        String self = entry.id().value();
        if (!run.hasScript()) {
            turns.add(new Turn(self, null, ExpectedReply.overlay(null, run.expect().output()).toString()));
            return turns;
        }
        for (JsonNode turn : run.script()) {
            String agent = turn.path("agent").asString(self);
            if (turn.has("tool")) {
                JsonNode arguments = turn.path("arguments");
                turns.add(new Turn(agent, turn.path("tool").asString(),
                        arguments.isMissingNode() ? "{}" : arguments.toString()));
            }
            else {
                JsonNode reply = turn.path("reply");
                turns.add(new Turn(agent, null, reply.isString() ? reply.asString() : reply.toString()));
            }
        }
        return turns;
    }

    /** One scripted turn: the agent it is for, the tool it calls or {@code null}, and the reply or the arguments. */
    record Turn(String agent, String tool, String text) {
    }
}
