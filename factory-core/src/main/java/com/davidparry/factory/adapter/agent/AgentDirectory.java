package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.Skill;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import io.modelcontextprotocol.spec.McpSchema.Tool;

/**
 * What every agent is made of, for someone looking at a run: the pack's model role, scope, prompt,
 * skills, tools and memory slices, the Java guard that checks its output, the MCP tools
 * {@link SpecMcpTools} gives it out of the servers this process is connected to, and the session
 * command server, which only the agents without the spec tools are given.
 *
 * <p>Packs are classpath files and the servers are connected at startup, so the directory is read
 * once and kept. A server that is not up is left out rather than failing the read, the way a
 * checkout leaves one out.
 */
@Component
public final class AgentDirectory {

    private final ClasspathAgentPackLoader packs;

    private final List<AgentBinding<?, ?>> bindings;

    private final List<McpSyncClient> clients;

    private Directory directory;

    @Autowired
    public AgentDirectory(ClasspathAgentPackLoader packs, List<AgentBinding<?, ?>> bindings,
            ObjectProvider<List<McpSyncClient>> clients) {
        this(packs, bindings, flatten(clients));
    }

    /** The same directory from lists already in hand, for a caller that is not Spring. */
    public AgentDirectory(ClasspathAgentPackLoader packs, List<AgentBinding<?, ?>> bindings,
            List<McpSyncClient> clients) {
        this.packs = Objects.requireNonNull(packs, "packs");
        this.bindings = List.copyOf(Objects.requireNonNull(bindings, "bindings"));
        this.clients = List.copyOf(Objects.requireNonNull(clients, "clients"));
    }

    /** Every pack on the classpath and every MCP server that answered, in pack and bean order. */
    public Directory read() {
        if (this.directory == null) {
            this.directory = build();
        }
        return this.directory;
    }

    /**
     * The command server the agents without the spec tools are given. It is started per session, not
     * as a shared client.
     */
    static final ServerView SESSION_COMMAND = new ServerView("factory-cli", "", List.of("run_command"));

    private Directory build() {
        List<ServerView> connected = servers();
        List<ServerView> servers = new ArrayList<>(connected);
        servers.add(SESSION_COMMAND);
        List<String> offered = servers.stream().flatMap(server -> server.tools().stream()).toList();
        Map<AgentId, AgentBinding<?, ?>> guards = new LinkedHashMap<>();
        this.bindings.forEach(binding -> guards.put(binding.id(), binding));
        List<AgentView> agents = new ArrayList<>();
        for (AgentPack pack : this.packs.load()) {
            AgentBinding<?, ?> binding = guards.get(pack.id());
            agents.add(new AgentView(pack.id().value(), pack.modelRole().name().toLowerCase(Locale.ROOT),
                    pack.scope(), pack.composedSystemPrompt(),
                    pack.skills().stream().map(AgentDirectory::skill).toList(),
                    pack.tools().stream().map(ToolId::value).toList(),
                    pack.reads().stream().map(AgentDirectory::read).toList(),
                    pack.writeMemories().stream().map(MemoryId::value).toList(), topic(pack.longTerm()),
                    pack.longTerm() != null && pack.longTerm().searchTool(), guard(binding), pack.id().improvement(),
                    attached(pack.id(), offered)));
        }
        return new Directory(List.copyOf(agents), List.copyOf(servers));
    }

    /** The tools of each connected server. A server that cannot be asked is left out. */
    private List<ServerView> servers() {
        List<ServerView> servers = new ArrayList<>();
        for (McpSyncClient client : this.clients) {
            try {
                List<String> tools = client.listTools().tools().stream().map(Tool::name).sorted().toList();
                Implementation server = client.getServerInfo();
                servers.add(new ServerView(server.name(), server.version(), tools));
            }
            catch (RuntimeException notUp) {
                // A server that is not up is left out, so the rest of the directory still reads.
            }
        }
        return List.copyOf(servers);
    }

    /** The MCP tools this agent is given. An improvement agent runs off the graph and gets none. */
    private static List<String> attached(AgentId agent, List<String> offered) {
        if (agent.improvement()) {
            return List.of();
        }
        return offered.stream().filter(tool -> SpecMcpTools.attach(agent, tool)).toList();
    }

    /** The guard's name, or null when the binding keeps every output unchanged or has no pack. */
    private static String guard(AgentBinding<?, ?> binding) {
        if (binding == null || binding.guard() instanceof OutputGuard.Identity) {
            return null;
        }
        return binding.guard().getClass().getSimpleName();
    }

    private static String topic(LongTermReference longTerm) {
        return longTerm == null ? null : longTerm.topic();
    }

    private static SkillView skill(Skill skill) {
        return new SkillView(skill.id().value(), skill.title(), skill.body());
    }

    private static ReadView read(MemoryRead read) {
        return new ReadView(read.slice().value(), read.mode().name().toLowerCase(Locale.ROOT),
                read.priority().name().toLowerCase(Locale.ROOT));
    }

    private static List<McpSyncClient> flatten(ObjectProvider<List<McpSyncClient>> clients) {
        List<McpSyncClient> found = new ArrayList<>();
        for (List<McpSyncClient> list : clients.orderedStream().toList()) {
            if (list != null) {
                found.addAll(list);
            }
        }
        return List.copyOf(found);
    }

    /** Every agent this factory knows and every MCP server it is connected to. */
    public record Directory(List<AgentView> agents, List<ServerView> servers) {
    }

    /**
     * One agent: what its pack asks of its model and its memory, and what the Java side adds.
     *
     * @param guard the output guard's class, or null when nothing corrects the output
     * @param improvement whether the agent judges a finished run instead of being a step of one
     * @param mcpTools the MCP tools it is given, out of what the connected servers offer
     */
    public record AgentView(String id, String modelRole, String scope, String systemPrompt, List<SkillView> skills,
            List<String> tools, List<ReadView> reads, List<String> writes, String longTermTopic, boolean memorySearch,
            String guard, boolean improvement, List<String> mcpTools) {
    }

    /** One skill, as it is appended to the agent's system prompt. */
    public record SkillView(String id, String title, String body) {
    }

    /** One slice the agent draws into its prompt, how much of it and how much it matters. */
    public record ReadView(String slice, String mode, String priority) {
    }

    /** One MCP server this process is connected to, and the tools it offers. */
    public record ServerView(String name, String version, List<String> tools) {
    }
}
