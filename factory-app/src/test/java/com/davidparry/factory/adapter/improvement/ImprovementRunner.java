package com.davidparry.factory.adapter.improvement;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import com.embabel.agent.api.common.OperationContext;

import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.bench.AgentCase;
import com.davidparry.factory.bench.BenchEntry;
import com.davidparry.factory.bench.CaseRun;
import com.davidparry.factory.bench.ExpectedReply;
import com.davidparry.factory.bench.SyntheticPass;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.ReplayTurn;

/**
 * Runs an improvement agent's case: the case's synthetic pass is read as the improvement agent
 * reads a stopped pass, and goes through {@link ImprovementSteps} with up to as many drafts as the
 * agent allows, where only the agent under test is asked a model, and only in a live suite. Every
 * other improvement agent the pass reaches answers from the case's script, or with a reply that lets
 * the steps go on: triage names the pass's first agent for a template change, draft edits the path it
 * is allowed, review accepts.
 */
public final class ImprovementRunner {

    private final ImprovementStore store;

    private final JsonMapper json;

    private final AgentPacks packs;

    private final Supplier<? extends OperationContext> contexts;

    /** {@code contexts} gives the Embabel operation context a live call runs in, and is asked only then. */
    public ImprovementRunner(ImprovementStore store, JsonMapper json, AgentPacks packs,
            Supplier<? extends OperationContext> contexts) {
        this.store = Objects.requireNonNull(store, "store");
        this.json = Objects.requireNonNull(json, "json");
        this.packs = Objects.requireNonNull(packs, "packs");
        this.contexts = Objects.requireNonNull(contexts, "contexts");
    }

    /** Runs {@code run}, with the agent under test on its model when {@code live}. */
    public CaseRun run(BenchEntry entry, AgentCase run, boolean live) {
        Instant started = Instant.now();
        Port port = new Port(entry.id(), live, run);
        JsonNode output = null;
        String error = null;
        try {
            SyntheticPass pass = this.json.treeToValue(run.input(), SyntheticPass.class);
            List<ReplayTurn> turns = new ArrayList<>();
            long sequence = 1;
            for (SyntheticPass.Turn turn : pass.turns()) {
                turns.add(new ReplayTurn(sequence++, turn.agent(), turn.attempt(), turn.parentAgent(), turn.model(),
                        turn.kind(), turn.payload()));
            }
            ImprovementCase input = new ImprovementCase(UUID.randomUUID().toString(),
                    AgentImprovementWorkflow.transcript(turns, pass.metrics()), AgentImprovementWorkflow.fallback(turns));
            Decision decision = new ImprovementSteps(this.store).judge(input, port,
                    ImprovementSteps.DraftLoop.upTo(ImprovementAgent.DRAFTS));
            output = output(decision, port.replies(entry.id()));
            error = port.failure;
        }
        catch (RuntimeException ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        return new CaseRun(run, entry.id().value(), output, null, error, port.calls, List.of(), List.of(), "",
                Duration.between(started, Instant.now()));
    }

    private JsonNode output(Decision decision, List<String> replies) {
        ObjectNode output = this.json.valueToTree(decision);
        ArrayNode all = JsonNodeFactory.instance.arrayNode();
        replies.forEach(all::add);
        output.set("replies", all);
        output.set("reply", replies.isEmpty() ? JsonNodeFactory.instance.nullNode()
                : ExpectedReply.parsed(JsonNodeFactory.instance.stringNode(replies.getLast())));
        return output;
    }

    private <T> T ask(AgentId agent, Class<T> type, String message) {
        return this.packs.pack(agent).runner(this.contexts.get())
                .rendering(agent.value())
                .createObject(type, Map.of("message", message));
    }

    /** A default reply for {@code agent} that keeps the steps going. */
    static JsonNode defaultReply(AgentId agent, String message, String firstAgent) {
        ObjectNode reply = JsonNodeFactory.instance.objectNode();
        switch (agent.value()) {
            case "improvement.triage" -> {
                reply.put("agent", firstAgent);
                reply.put("verdict", "missed");
                reply.put("changeKind", "pack");
                reply.put("suggestion", "State the rule this pass broke in the agent's prompt template.");
            }
            case "improvement.draft" -> {
                reply.put("suggestion", "State the rule this pass broke in the agent's prompt template.");
                ArrayNode files = reply.putArray("files");
                String path = allowedPath(message);
                if (path != null) {
                    files.addObject().put("path", path).put("content",
                            "Answer in the JSON your schema names, and cite each acceptance criterion by its id.\n");
                }
            }
            default -> {
                reply.put("accepted", true);
                reply.put("suggestion", "The draft fixes the failure and stays inside the allowed paths.");
            }
        }
        return reply;
    }

    /** The first file the {@code Allowed paths:} line of a draft request names, or null when it allows none. */
    static String allowedPath(String message) {
        for (String line : message.split("\n")) {
            if (!line.startsWith("Allowed paths: ")) {
                continue;
            }
            String allowed = line.substring("Allowed paths: ".length()).strip();
            if (allowed.endsWith(".jinja")) {
                return allowed.split(" or ")[0];
            }
            if (allowed.startsWith("a .java file under ")) {
                return allowed.substring("a .java file under ".length()) + "com/davidparry/factory/BenchFix.java";
            }
            if (allowed.startsWith("an application yml file under ")) {
                return allowed.substring("an application yml file under ".length()) + "application.yml";
            }
            return null;
        }
        return null;
    }

    /**
     * The steps' model: the agent under test on its model when live, every other agent, and the
     * agent under test offline, on the case's script and then on default replies, recording each call.
     */
    private final class Port implements ImprovementSteps.Model {

        private final AgentId underTest;

        private final boolean live;

        private final AgentCase run;

        private final Map<String, Deque<JsonNode>> scripts = new HashMap<>();

        private final List<CaseRun.ModelCall> calls = new ArrayList<>();

        private String failure;

        Port(AgentId underTest, boolean live, AgentCase run) {
            this.underTest = underTest;
            this.live = live;
            this.run = run;
            if (run.script().isObject()) {
                run.script().properties().forEach(replies -> {
                    Deque<JsonNode> queue = new ArrayDeque<>();
                    replies.getValue().forEach(queue::add);
                    this.scripts.put(replies.getKey(), queue);
                });
            }
        }

        @Override
        public <T> T ask(AgentId agent, Class<T> type, String message) {
            if (this.live && agent.equals(this.underTest)) {
                try {
                    T reply = ImprovementRunner.this.ask(agent, type, message);
                    this.calls.add(new CaseRun.ModelCall(agent.value(), "live", message,
                            ImprovementRunner.this.json.writeValueAsString(reply)));
                    return reply;
                }
                catch (RuntimeException ex) {
                    this.failure = this.failure != null ? this.failure
                            : agent + "'s model call failed: " + ex.getClass().getSimpleName() + ": " + ex.getMessage();
                    this.calls.add(new CaseRun.ModelCall(agent.value(), "live", message,
                            "failed: " + ex.getClass().getSimpleName()));
                    throw ex;
                }
            }
            String reply = scripted(agent, message);
            this.calls.add(new CaseRun.ModelCall(agent.value(), "scripted", message, reply));
            return ImprovementRunner.this.json.treeToValue(
                    ExpectedReply.parsed(JsonNodeFactory.instance.stringNode(reply)), type);
        }

        private String scripted(AgentId agent, String message) {
            Deque<JsonNode> queue = this.scripts.get(agent.value());
            if (queue != null && !queue.isEmpty()) {
                JsonNode next = queue.poll();
                return next.isString() ? next.asString() : next.toString();
            }
            JsonNode reply = defaultReply(agent, message, firstAgent());
            if (agent.equals(this.underTest)) {
                Map<String, AgentCase.Matcher> own = new LinkedHashMap<>();
                this.run.expect().output().forEach((pointer, matcher) -> {
                    if (pointer.startsWith("/reply/")) {
                        own.put(pointer.substring("/reply".length()), matcher);
                    }
                });
                reply = ExpectedReply.overlay(reply, own);
            }
            return reply.toString();
        }

        private String firstAgent() {
            for (JsonNode turn : this.run.input().path("turns")) {
                String agent = turn.path("agent").asString("");
                if (!agent.isBlank() && !agent.startsWith("improvement.")) {
                    return agent;
                }
            }
            return AgentId.READINESS.value();
        }

        List<String> replies(AgentId agent) {
            return this.calls.stream().filter(call -> call.agent().equals(agent.value())).map(CaseRun.ModelCall::reply)
                    .toList();
        }
    }
}
