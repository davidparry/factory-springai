package com.davidparry.factory.adapter.improvement;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.chat.client.ChatClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.bench.AgentCase;
import com.davidparry.factory.bench.BenchEntry;
import com.davidparry.factory.bench.CaseRun;
import com.davidparry.factory.bench.ExpectedReply;
import com.davidparry.factory.bench.SyntheticPass;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.ImprovementModels;

/**
 * Runs an improvement agent's case: the case's synthetic pass goes into
 * {@link GraphImprovementWorkflow} on {@link ImprovementModels}, where only the agent under test is
 * asked a model, and only in a live suite. Every other improvement agent the pass reaches answers
 * from the case's script, or with a reply that lets the workflow go on: triage names the pass's
 * first agent for a pack change, draft edits the path it is allowed, review accepts.
 */
public final class ImprovementRunner {

    private final ClasspathAgentPackLoader packs;

    private final ImprovementStore store;

    private final JsonMapper json;

    private final GuardedChatClientFactory models;

    private final Map<AgentId, ChatClient> clients = new ConcurrentHashMap<>();

    /** {@code models} may be null for a runner that is never live. */
    public ImprovementRunner(ClasspathAgentPackLoader packs, ImprovementStore store, JsonMapper json,
            GuardedChatClientFactory models) {
        this.packs = Objects.requireNonNull(packs, "packs");
        this.store = Objects.requireNonNull(store, "store");
        this.json = Objects.requireNonNull(json, "json");
        this.models = models;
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
            LeasedPass leased = new LeasedPass(UUID.randomUUID(), new WorkId("bench-" + run.id().replace('~', '-')),
                    pass.status(), pass.metrics());
            Decision decision = new GraphImprovementWorkflow(this.packs, this.store, new ImprovementModels(port))
                    .decide(leased, turns);
            output = output(decision, port.replies(entry.id()));
            error = port.failure;
        }
        catch (RuntimeException ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        return new CaseRun(run, entry.id().value(), output, null, error, port.calls, List.of(), List.of(),
                port.systems.getOrDefault(entry.id(), ""), Duration.between(started, Instant.now()));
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

    private String ask(AgentId agent, String system, String user) {
        ChatClient client = this.clients.computeIfAbsent(agent, id -> {
            ResolvedModel model = Objects.requireNonNull(this.models, "a live run needs the chat clients")
                    .candidates(id, ModelRole.DECISION, LlmOptions.none()).getFirst();
            return this.models.builderFor(model).build();
        });
        return client.prompt().system(system).user(user).call().content();
    }

    /** A default reply for {@code agent} that keeps the workflow going. */
    static JsonNode defaultReply(AgentId agent, String user, String firstAgent) {
        ObjectNode reply = JsonNodeFactory.instance.objectNode();
        switch (agent.value()) {
            case "improvement.triage" -> {
                reply.put("agent", firstAgent);
                reply.put("verdict", "missed");
                reply.put("changeKind", "pack");
                reply.put("suggestion", "State the rule this pass broke in the agent's system prompt.");
            }
            case "improvement.draft" -> {
                reply.put("suggestion", "State the rule this pass broke in the agent's system prompt.");
                ArrayNode files = reply.putArray("files");
                String path = allowedPath(user);
                if (path != null) {
                    String content = path.endsWith(".java") ? "package com.davidparry.factory; class BenchFix {}"
                            : path.endsWith(".yml") ? keptApplication(path)
                            : "Answer in the JSON your schema names, and cite each acceptance criterion by its id.\n";
                    files.addObject().put("path", path).put("content", content);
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
    static String allowedPath(String user) {
        for (String line : user.split("\n")) {
            if (!line.startsWith("Allowed paths: ")) {
                continue;
            }
            String allowed = line.substring("Allowed paths: ".length()).strip();
            int system = allowed.indexOf("system.md");
            if (system >= 0) {
                return allowed.substring(0, system + "system.md".length());
            }
            if (allowed.startsWith("a .java file in com.davidparry.factory ")) {
                return "factory-core/src/main/java/com/davidparry/factory/BenchFix.java";
            }
            if (allowed.startsWith("an application yml file under ")) {
                return allowed.substring("an application yml file under ".length()) + "application.yml";
            }
            return null;
        }
        return null;
    }

    /** The shipped application file with one unprotected key changed, so a default draft stays allowlisted. */
    static String keptApplication(String path) {
        Path start = Path.of("").toAbsolutePath();
        while (start != null) {
            Path file = start.resolve(path);
            if (Files.isRegularFile(file)) {
                try {
                    return Files.readString(file).replace("max-per-file: 20", "max-per-file: 21");
                }
                catch (IOException ex) {
                    return "";
                }
            }
            start = start.getParent();
        }
        return "";
    }

    /**
     * The workflow's model: the agent under test on its model when live, every other agent, and the
     * agent under test offline, on the case's script and then on default replies, recording each call.
     */
    private final class Port implements ImprovementModels.Answer {

        private final AgentId underTest;

        private final boolean live;

        private final AgentCase run;

        private final Map<String, Deque<JsonNode>> scripts = new HashMap<>();

        private final List<CaseRun.ModelCall> calls = new ArrayList<>();

        private final Map<AgentId, String> systems = new LinkedHashMap<>();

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
        public String ask(AgentId agent, String system, String user) {
            this.systems.putIfAbsent(agent, system);
            String reply;
            String model;
            if (this.live && agent.equals(this.underTest)) {
                model = "live";
                try {
                    reply = ImprovementRunner.this.ask(agent, system, user);
                }
                catch (RuntimeException ex) {
                    this.failure = this.failure != null ? this.failure
                            : agent + "'s model call failed: " + ex.getClass().getSimpleName() + ": " + ex.getMessage();
                    this.calls.add(new CaseRun.ModelCall(agent.value(), model, system + "\n\n" + user,
                            "failed: " + ex.getClass().getSimpleName()));
                    throw ex;
                }
            }
            else {
                model = "scripted";
                reply = scripted(agent, user);
            }
            this.calls.add(new CaseRun.ModelCall(agent.value(), model, system + "\n\n" + user,
                    reply == null ? "" : reply));
            return reply;
        }

        private String scripted(AgentId agent, String user) {
            Deque<JsonNode> queue = this.scripts.get(agent.value());
            if (queue != null && !queue.isEmpty()) {
                JsonNode next = queue.poll();
                return next.isString() ? next.asString() : next.toString();
            }
            JsonNode reply = defaultReply(agent, user, firstAgent());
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
                if (!agent.isBlank() && !Replay.improvementAgent(agent)) {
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
