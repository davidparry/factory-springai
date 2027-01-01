package com.davidparry.factory.domain.agent;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;

/**
 * Runtime recipe: a loaded {@link AgentPack} joined to an {@link AgentBinding}, so the pack's policy
 * travels with the binding's types, user message and output guard.
 *
 * @param longTerm the long-term memory the agent sees, or {@code null} for none
 * @param llm what the agent asks of its model, over its category's default
 * @param toolContract how many times each tool must run, or none
 * @param contract the version of the pack's contract and the checks it requires; the defaults for none
 * @param episodes how many episodes of earlier work the agent sees, or {@code null} for none
 * @param profile the profile the pack was composed with; empty for none
 * @param mcpTools MCP tools from a server other than the factory's own that the pack lists; empty
 *        when the pack names none
 */
public record AgentSpec<I, O>(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills,
        List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, Class<I> inputType,
        Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard, LongTermReference longTerm,
        LlmOptions llm, ToolContract toolContract, AgentContract contract, EpisodesReference episodes,
        CompiledProfile profile, List<String> mcpTools, AgentOptions<I, O> options) {

    public AgentSpec {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(modelRole, "modelRole");
        Objects.requireNonNull(systemPrompt, "systemPrompt");
        if (systemPrompt.isBlank()) {
            throw new IllegalArgumentException("Agent " + id + " needs a system prompt");
        }
        llm = llm == null ? LlmOptions.none() : llm;
        contract = contract == null ? AgentContract.defaults() : contract;
        profile = profile == null ? CompiledProfile.empty() : profile;
        skills = skills == null ? List.of() : List.copyOf(skills);
        tools = tools == null ? List.of() : List.copyOf(tools);
        reads = reads == null ? List.of() : List.copyOf(reads);
        writeMemories = writeMemories == null ? List.of() : List.copyOf(writeMemories);
        mcpTools = mcpTools == null ? List.of() : List.copyOf(mcpTools);
        options = Objects.requireNonNullElse(options, AgentOptions.defaults());
        toolContract = (toolContract == null ? ToolContract.none() : toolContract).checkedAgainst(tools);
        Objects.requireNonNull(inputType, "inputType");
        Objects.requireNonNull(outputType, "outputType");
        Objects.requireNonNull(userMessage, "userMessage");
        Objects.requireNonNull(guard, "guard");
        requireDistinct(id, "skill", skills.stream().map(Skill::id).toList());
        requireDistinct(id, "tool", tools);
        requireDistinct(id, "mcp tool", mcpTools);
        requireDistinct(id, "read memory", reads.stream().map(MemoryRead::slice).toList());
        requireDistinct(id, "write memory", writeMemories);
    }

    /** A spec with the default options. */
    public AgentSpec(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, Class<I> inputType, Class<O> outputType,
            Function<I, String> userMessage, OutputGuard<O> guard, LongTermReference longTerm, LlmOptions llm,
            ToolContract toolContract, AgentContract contract, EpisodesReference episodes, CompiledProfile profile,
            List<String> mcpTools) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, inputType, outputType, userMessage,
                guard, longTerm, llm, toolContract, contract, episodes, profile, mcpTools, null);
    }

    /** A spec without {@code mcp-tools}. */
    public AgentSpec(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, Class<I> inputType, Class<O> outputType,
            Function<I, String> userMessage, OutputGuard<O> guard, LongTermReference longTerm, LlmOptions llm,
            ToolContract toolContract, AgentContract contract, EpisodesReference episodes, CompiledProfile profile) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, inputType, outputType, userMessage,
                guard, longTerm, llm, toolContract, contract, episodes, profile, null);
    }

    private static void requireDistinct(AgentId agentId, String kind, List<?> values) {
        if (new HashSet<>(values).size() != values.size()) {
            throw new IllegalArgumentException("Agent " + agentId + " lists a " + kind + " more than once");
        }
    }

    /** Joins {@code pack} to {@code binding}, failing when their ids differ. */
    public static <I, O> AgentSpec<I, O> compose(AgentPack pack, AgentBinding<I, O> binding) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(binding, "binding");
        if (!pack.id().equals(binding.id())) {
            throw new IllegalArgumentException(
                    "Pack '%s' cannot be bound to '%s'".formatted(pack.id(), binding.id()));
        }
        return new AgentSpec<>(pack.id(), pack.modelRole(), pack.systemPrompt(), pack.skills(), pack.tools(),
                pack.reads(), pack.writeMemories(), binding.inputType(), binding.outputType(),
                binding.userMessage(), binding.guard(), pack.longTerm(), pack.llm(), pack.toolContract(),
                pack.contract(), pack.episodes(), pack.profile(), pack.mcpTools(), binding.options());
    }

    /**
     * System prompt plus every skill body, in spec order, then the profile's instructions for this
     * agent. Skills specialise the prompt; they do not replace it. It is the pack's
     * {@link AgentPack#composedSystemPrompt()}, word for word.
     */
    public String composedSystemPrompt() {
        return SystemPrompts.compose(this.systemPrompt, this.skills, this.profile.instructionsFor(this.id));
    }

    public static <I, O> Builder<I, O> of(AgentId id, Class<I> inputType, Class<O> outputType) {
        return new Builder<>(id, inputType, outputType);
    }

    public static final class Builder<I, O> {

        private final AgentId id;

        private final Class<I> inputType;

        private final Class<O> outputType;

        private ModelRole modelRole;

        private String systemPrompt;

        private List<Skill> skills = List.of();

        private List<ToolId> tools = List.of();

        private List<MemoryId> latestReads = List.of();

        private List<MemoryId> allReads = List.of();

        private List<MemoryRead> reads;

        private List<MemoryId> writeMemories = List.of();

        private Function<I, String> userMessage;

        private OutputGuard<O> guard = OutputGuard.none();

        private LongTermReference longTerm;

        private LlmOptions llm;

        private ToolContract toolContract = ToolContract.none();

        private AgentContract contract;

        private EpisodesReference episodes;

        private List<String> mcpTools = List.of();

        private AgentOptions<I, O> options = AgentOptions.defaults();

        private Builder(AgentId id, Class<I> inputType, Class<O> outputType) {
            this.id = id;
            this.inputType = inputType;
            this.outputType = outputType;
        }

        public Builder<I, O> modelRole(ModelRole modelRole) {
            this.modelRole = modelRole;
            return this;
        }

        public Builder<I, O> systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public Builder<I, O> skills(Skill... skills) {
            this.skills = List.of(skills);
            return this;
        }

        public Builder<I, O> tools(ToolId... tools) {
            this.tools = List.of(tools);
            return this;
        }

        /** Slices whose newest visible entry the prompt draws. */
        public Builder<I, O> readMemories(MemoryId... memories) {
            this.latestReads = List.of(memories);
            return this;
        }

        /** Slices whose every visible entry the prompt draws, oldest first, after the latest reads. */
        public Builder<I, O> readAllMemories(MemoryId... memories) {
            this.allReads = List.of(memories);
            return this;
        }

        /**
         * Reads with their priorities and orders, in this order; replaces {@link #readMemories} and
         * {@link #readAllMemories}.
         */
        public Builder<I, O> reads(MemoryRead... reads) {
            this.reads = List.of(reads);
            return this;
        }

        public Builder<I, O> writeMemories(MemoryId... memories) {
            this.writeMemories = List.of(memories);
            return this;
        }

        public Builder<I, O> userMessage(Function<I, String> userMessage) {
            this.userMessage = userMessage;
            return this;
        }

        public Builder<I, O> guard(OutputGuard<O> guard) {
            this.guard = guard;
            return this;
        }

        public Builder<I, O> longTerm(LongTermReference longTerm) {
            this.longTerm = longTerm;
            return this;
        }

        public Builder<I, O> llm(LlmOptions llm) {
            this.llm = llm;
            return this;
        }

        public Builder<I, O> toolContract(ToolContract toolContract) {
            this.toolContract = toolContract;
            return this;
        }

        public Builder<I, O> contract(AgentContract contract) {
            this.contract = contract;
            return this;
        }

        public Builder<I, O> episodes(EpisodesReference episodes) {
            this.episodes = episodes;
            return this;
        }

        /** MCP tools from a server other than the factory's own that this agent may call. */
        public Builder<I, O> mcpTools(String... mcpTools) {
            this.mcpTools = List.of(mcpTools);
            return this;
        }

        public Builder<I, O> options(AgentOptions<I, O> options) {
            this.options = options;
            return this;
        }

        public AgentSpec<I, O> build() {
            List<MemoryRead> reads = this.reads != null ? this.reads
                    : Stream.concat(this.latestReads.stream().map(MemoryRead::latest),
                            this.allReads.stream().map(MemoryRead::all)).toList();
            return new AgentSpec<>(this.id, this.modelRole, this.systemPrompt, this.skills, this.tools, reads,
                    this.writeMemories, this.inputType, this.outputType, this.userMessage, this.guard, this.longTerm,
                    this.llm, this.toolContract, this.contract, this.episodes, null, this.mcpTools, this.options);
        }
    }
}
