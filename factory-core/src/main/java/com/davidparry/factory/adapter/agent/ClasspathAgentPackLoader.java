package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternUtils;
import org.springframework.stereotype.Component;

import com.davidparry.factory.adapter.yaml.YamlBinding;
import com.davidparry.factory.domain.agent.AgentContract;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.CompiledProfile;
import com.davidparry.factory.domain.agent.EpisodesReference;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.Skill;
import com.davidparry.factory.domain.agent.SkillId;
import com.davidparry.factory.domain.agent.ToolContract;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.ReadMode;
import com.davidparry.factory.domain.memory.ReadOrder;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.model.PromptCache;

/**
 * Loads every agent pack on the classpath, each {@code agents/<pack>/agent.md} with its sibling
 * {@code system.md} and the {@code skills/*.md} files it lists, as an {@link AgentPack} composed
 * with the factory's {@link CompiledProfile}. Optional {@code mcp-tools} names MCP tools from a
 * server other than the factory's own. A pack without an {@code id}, a {@code model-role} or
 * a non-blank {@code system.md}, a pack whose {@code scope} is blank, a listed skill without its
 * file, a skill file the pack does not list, a profile rule for an agent no pack defines, and a
 * classpath without any pack all fail startup.
 *
 * <p>Front matter is bound onto {@link Manifest} with Boot's binder, so its keys are relaxed the way
 * {@code application.yml}'s are, and a key nothing reads is refused rather than ignored, because a
 * misspelt key would silently leave a slice out of the prompt. The {@code human} block, the rules
 * that stop a run for a person, is read by {@link HumanBlock} instead, and a pack with one also
 * reads every {@code human-decisions} entry.
 */
@Component
public class ClasspathAgentPackLoader {

    private static final String AGENT_PATTERN = "classpath*:agents/*/agent.md";

    private static final String CLASSPATH = "classpath:";

    /** The block {@link HumanBlock} reads, kept away from the binder so its schemas keep their keys. */
    private static final String HUMAN = "human";

    /** The block that shows the agent earlier steps like its own, even when it sets nothing. */
    private static final String EPISODES = "episodes";

    static final double DEFAULT_MIN_CONFIDENCE = 0.5;

    static final int DEFAULT_EAGER_LIMIT = 5;

    /** A memory read may be written as just its slice's name. */
    private static final ConversionService CONVERSIONS = conversions();

    /** What {@code agent.md}'s front matter may set. */
    record Manifest(String id, ModelRole modelRole, String scope, List<String> skills, List<String> tools,
            Map<String, Integer> toolMinimums, Map<String, Integer> toolMaximums, Memories memories,
            LongTerm longTerm, Llm llm, Integer contractVersion, List<String> requiredChecks, Episodes episodes,
            List<String> mcpTools, Boolean autoApprove) {
    }

    record Episodes(Integer limit, Boolean staged) {
    }

    record Memories(List<ReadItem> read, List<ReadItem> readAll, List<String> write) {
    }

    record ReadItem(String slice, ReadPriority priority, ReadOrder order) {
    }

    record LongTerm(String topic, List<KnowledgeType> types, Double minConfidence, Eager eager, Boolean searchTool,
            Boolean staged) {
    }

    record Eager(EagerOrder order, Integer limit) {
    }

    enum EagerOrder {

        CONFIDENCE(PropositionQuery.Order.EFFECTIVE_CONFIDENCE),

        IMPORTANCE(PropositionQuery.Order.IMPORTANCE),

        RECENCY(PropositionQuery.Order.RECENCY);

        private final PropositionQuery.Order order;

        EagerOrder(PropositionQuery.Order order) {
            this.order = order;
        }
    }

    record Llm(String provider, String model, Double temperature, Double topP, Integer topK, Integer seed,
            Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache,
            String promptCacheTtl) {
    }

    record SkillManifest(String title) {
    }

    private final ResourcePatternResolver resolver;

    private final CompiledProfile profile;

    /** Packs composed with no profile, so each prompt is its pack's alone. */
    public ClasspathAgentPackLoader(ResourceLoader resourceLoader) {
        this(resourceLoader, CompiledProfile.empty());
    }

    @Autowired
    public ClasspathAgentPackLoader(ResourceLoader resourceLoader, CompiledProfile profile) {
        this.resolver = ResourcePatternUtils.getResourcePatternResolver(resourceLoader);
        this.profile = Objects.requireNonNull(profile, "profile");
    }

    /**
     * The repository directory of the pack with {@code id}, such as {@code agents/readiness/}, or
     * empty when no pack has that id.
     */
    public Optional<String> packDirectory(AgentId id) {
        return findManifest(id).map(manifest -> directoryOf(manifest).substring(CLASSPATH.length()));
    }

    private Optional<Resource> findManifest(AgentId id) {
        Objects.requireNonNull(id, "id");
        for (Resource manifest : manifests()) {
            FrontMatter.Parsed parsed = FrontMatter.parse(read(manifest));
            Object named = parsed.attributes().get("id");
            if (named != null && id.value().equals(named.toString().strip())) {
                return Optional.of(manifest);
            }
        }
        return Optional.empty();
    }

    /** The existing, editable classpath files of a pack, including the original skill front matter. */
    public Map<String, String> packSources(AgentId id) {
        Map<String, String> sources = new LinkedHashMap<>();
        findManifest(id).ifPresent(manifest -> {
            String directory = directoryOf(manifest).substring(CLASSPATH.length());
            AgentPack pack = loadPack(manifest);
            List<String> paths = new ArrayList<>();
            paths.add(directory + "system.md");
            pack.skills().forEach(skill -> paths.add(directory + "skills/" + skill.id().value() + ".md"));
            paths.forEach(path -> sources.put(path, read(this.resolver.getResource(CLASSPATH + path))));
        });
        return Collections.unmodifiableMap(sources);
    }

    /** Every pack on the classpath, sorted by agent id, each composed with the profile. */
    public List<AgentPack> load() {
        Resource[] manifests = manifests();
        if (manifests.length == 0) {
            throw new IllegalStateException("No agent packs found on the classpath at agents/*/agent.md");
        }
        List<AgentPack> packs = new ArrayList<>();
        for (Resource manifest : manifests) {
            packs.add(loadPack(manifest));
        }
        packs.sort(Comparator.comparing(pack -> pack.id().value()));
        this.profile.requireKnownAgents(packs.stream().map(AgentPack::id).toList());
        return List.copyOf(packs);
    }

    private Resource[] manifests() {
        try {
            return this.resolver.getResources(AGENT_PATTERN);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Failed to scan " + AGENT_PATTERN, ex);
        }
    }

    private AgentPack loadPack(Resource manifest) {
        String directory = directoryOf(manifest);
        FrontMatter.Parsed parsed = FrontMatter.parse(read(manifest));
        Object named = parsed.attributes().get("id");
        String subject = named == null || named.toString().isBlank() ? "Agent pack at " + directory
                : "Agent pack '" + named.toString().strip() + "'";
        Map<String, Object> attributes = new LinkedHashMap<>(parsed.attributes());
        Object human = attributes.remove(HUMAN);
        Manifest declared = bind(subject, attributes, "", Manifest.class)
                .orElseGet(() -> new Manifest(null, null, null, null, null, null, null, null, null, null, null, null,
                        null, null, null));

        AgentId id = new AgentId(required(text(declared.id()), "id", directory));
        ModelRole role = required(declared.modelRole(), "model-role", directory);
        if (declared.scope() != null && declared.scope().isBlank()) {
            throw new IllegalStateException("%s has a blank scope; say what it accepts, or remove the key"
                    .formatted(subject));
        }
        LlmOptions llm = llmOptions(declared.llm());
        String systemPrompt = readSystemPrompt(directory, id);

        Map<SkillId, Skill> skillFiles = loadSkillFiles(directory);
        List<Skill> skills = resolveSkills(id, names(declared.skills()), skillFiles);
        List<ToolId> tools = names(declared.tools()).stream().map(ToolId::new).toList();

        Memories memories = declared.memories() == null ? new Memories(null, null, null) : declared.memories();
        List<MemoryRead> reads = reads(id, memories);
        List<MemoryId> write = names(memories.write()).stream().map(MemoryId::new).toList();
        LongTermReference longTerm = longTerm(id, declared.longTerm());
        if (longTerm != null && longTerm.searchTool() && !tools.contains(MemorySearchTools.ID)) {
            tools = Stream.concat(tools.stream(), Stream.of(MemorySearchTools.ID)).toList();
        }
        ToolContract toolContract = parseToolContract(id, tools, declared.toolMinimums(), declared.toolMaximums());
        HumanRules rules = HumanBlock.parse(id, human);
        if (!rules.isEmpty() && reads.stream().noneMatch(read -> read.slice().equals(MemoryId.HUMAN_DECISIONS))) {
            reads = Stream.concat(reads.stream(), Stream.of(MemoryRead.all(MemoryId.HUMAN_DECISIONS))).toList();
        }
        AgentContract contract = contract(subject, declared);
        EpisodesReference episodes = attributes.containsKey(EPISODES) ? episodes(subject, declared.episodes()) : null;

        return new AgentPack(id, role, systemPrompt, skills, tools, reads, write, longTerm, llm, toolContract,
                text(declared.scope()), rules, contract, episodes, this.profile, names(declared.mcpTools()),
                declared.autoApprove() == null || declared.autoApprove());
    }

    /**
     * {@code contract-version} is 1 unless set, and {@code required-checks} names the checks, such
     * as {@code readiness-guard}, that must be bound to the agent before the factory starts.
     */
    private static AgentContract contract(String subject, Manifest declared) {
        try {
            return new AgentContract(declared.contractVersion() == null ? 1 : declared.contractVersion(),
                    names(declared.requiredChecks()).stream().map(CheckId::new).toList());
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException("%s has an invalid contract: %s".formatted(subject, ex.getMessage()), ex);
        }
    }

    /**
     * An {@code episodes} block, even an empty one, shows the agent up to {@code limit} episodes, 3
     * unless set; {@code staged: true} holds them back from its prompts until
     * {@code factory.memory.v2.compose.agents} names it.
     */
    private static EpisodesReference episodes(String subject, Episodes block) {
        try {
            return block == null ? new EpisodesReference(EpisodesReference.DEFAULT_LIMIT)
                    : new EpisodesReference(block.limit() == null ? EpisodesReference.DEFAULT_LIMIT : block.limit(),
                            Boolean.TRUE.equals(block.staged()));
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException("%s has an invalid episodes block: %s".formatted(subject,
                    ex.getMessage()), ex);
        }
    }

    /**
     * {@code tool-minimums} names how many times each pack tool must run, and {@code tool-maximums}
     * how many times each may run in one model call. The maps are read after {@code memory} has been
     * added for a pack that searches long-term memory, so that tool can have limits. A missing map
     * sets none.
     */
    static ToolContract parseToolContract(AgentId id, List<ToolId> tools, Object minimums, Object maximums) {
        Map<ToolId, Integer> least = toolCounts(id, "tool-minimums", minimums);
        Map<ToolId, Integer> most = toolCounts(id, "tool-maximums", maximums);
        try {
            return new ToolContract(least, most).checkedAgainst(tools);
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Agent pack '%s' has invalid tool limits: %s".formatted(id, ex.getMessage()), ex);
        }
    }

    private static Map<ToolId, Integer> toolCounts(AgentId id, String key, Object raw) {
        if (raw == null) {
            return Map.of();
        }
        if (!(raw instanceof Map<?, ?> map)) {
            throw new IllegalStateException("Agent pack '%s' needs a mapping under %s".formatted(id, key));
        }
        Map<ToolId, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String name = entry.getKey() == null ? "" : entry.getKey().toString().strip();
            if (name.isEmpty()) {
                throw new IllegalStateException("Agent pack '%s' has an entry in %s without a tool".formatted(id, key));
            }
            counts.put(new ToolId(name), wholeNumber(id, key, name, entry.getValue()));
        }
        return counts;
    }

    private static int wholeNumber(AgentId id, String key, String tool, Object value) {
        if (value instanceof Integer number) {
            return number;
        }
        if (value instanceof Long number && number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
            return number.intValue();
        }
        throw new IllegalStateException(
                "Agent pack '%s' has '%s' in %s.%s; use a whole number".formatted(id, value, key, tool));
    }

    /**
     * {@code llm} is what the agent asks of its model over its category's default: {@code provider}
     * and {@code model}, the sampling keys {@code temperature}, {@code top-p}, {@code top-k} and
     * {@code seed}, and the model keys {@code max-tokens}, {@code effort}, {@code num-ctx},
     * {@code think}, {@code prompt-cache} and {@code prompt-cache-ttl}. Every key is optional; the
     * values are checked against the model at startup.
     */
    static LlmOptions parseLlm(AgentId id, Object raw) {
        return llmOptions(bind(named(id), block("llm", raw), "llm", Llm.class).orElse(null));
    }

    private static LlmOptions llmOptions(Llm llm) {
        if (llm == null) {
            return LlmOptions.none();
        }
        return new LlmOptions(text(llm.provider()), text(llm.model()), llm.temperature(), llm.topP(), llm.topK(),
                llm.seed(), llm.maxTokens(), text(llm.effort()), llm.numCtx(), llm.think(), llm.promptCache(),
                text(llm.promptCacheTtl()));
    }

    /**
     * {@code long-term} names the long-term memory an agent sees: a {@code topic}, the knowledge
     * {@code types}, a {@code min-confidence}, how many propositions go into the prompt up front
     * ({@code eager: { order: importance, limit: 5 }}, ordered by confidence, importance or
     * recency), whether the model gets the {@code memorySearch} tool ({@code search-tool}), and
     * whether the facts wait for {@code factory.memory.v2.compose.agents} to name the agent
     * ({@code staged}).
     */
    static LongTermReference parseLongTerm(AgentId id, Object raw) {
        return longTerm(id, bind(named(id), block("long-term", raw), "long-term", LongTerm.class).orElse(null));
    }

    private static LongTermReference longTerm(AgentId id, LongTerm block) {
        if (block == null) {
            return null;
        }
        String topic = text(block.topic());
        if (topic == null) {
            throw new IllegalStateException("Agent pack '%s' needs a topic under long-term".formatted(id));
        }
        Eager eager = block.eager() == null ? new Eager(null, null) : block.eager();
        try {
            return new LongTermReference(topic, block.types() == null ? new LinkedHashSet<>()
                    : new LinkedHashSet<>(block.types()),
                    block.minConfidence() == null ? DEFAULT_MIN_CONFIDENCE : block.minConfidence(),
                    eager.order() == null ? PropositionQuery.Order.IMPORTANCE : eager.order().order,
                    eager.limit() == null ? DEFAULT_EAGER_LIMIT : eager.limit(), Boolean.TRUE.equals(block.searchTool()),
                    Boolean.TRUE.equals(block.staged()));
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Agent pack '%s' has an invalid long-term block: %s".formatted(id,
                    ex.getMessage()), ex);
        }
    }

    /**
     * {@code read} draws the newest entry of each slice and {@code read-all} every entry, so a slice
     * may be listed under only one of them.
     *
     * <p>An item is a slice name, which reads it as {@code preferred} and newest first, or a mapping
     * such as {@code { slice: requirements, priority: required }} with an optional
     * {@code order: newest-first} or {@code oldest-first}.
     */
    static List<MemoryRead> parseReads(AgentId id, Map<String, Object> memories) {
        return reads(id, bind(named(id), block("memories", memories), "memories", Memories.class)
                .orElseGet(() -> new Memories(null, null, null)));
    }

    private static List<MemoryRead> reads(AgentId id, Memories memories) {
        List<MemoryRead> latest = reads(id, "read", memories.read(), ReadMode.LATEST);
        List<MemoryRead> all = reads(id, "read-all", memories.readAll(), ReadMode.ALL);
        List<MemoryId> allSlices = all.stream().map(MemoryRead::slice).toList();
        List<MemoryId> both = latest.stream().map(MemoryRead::slice).filter(allSlices::contains).toList();
        if (!both.isEmpty()) {
            throw new IllegalStateException("Agent pack '%s' lists %s under both memories.read and memories.read-all"
                    .formatted(id, both));
        }
        return Stream.concat(latest.stream(), all.stream()).toList();
    }

    private static List<MemoryRead> reads(AgentId id, String key, List<ReadItem> items, ReadMode mode) {
        if (items == null) {
            return List.of();
        }
        List<MemoryRead> reads = new ArrayList<>();
        for (ReadItem item : items) {
            String slice = text(item.slice());
            if (slice == null) {
                throw new IllegalStateException(
                        "Agent pack '%s' has an item without a slice in memories.%s".formatted(id, key));
            }
            reads.add(new MemoryRead(new MemoryId(slice), mode,
                    item.priority() == null ? ReadPriority.PREFERRED : item.priority(),
                    item.order() == null ? ReadOrder.NEWEST_FIRST : item.order()));
        }
        return List.copyOf(reads);
    }

    private static <T> Optional<T> bind(String subject, Map<?, ?> yaml, String root, Class<T> type) {
        return YamlBinding.bind(yaml, root, type, CONVERSIONS, problem -> refused(subject, problem));
    }

    private static IllegalStateException refused(String subject, YamlBinding.Problem problem) {
        return new IllegalStateException(switch (problem) {
            case YamlBinding.Unknown(String block, List<String> keys, List<String> allowed) ->
                    "%s has unknown keys %s in %s; use %s".formatted(subject, keys,
                            block.isEmpty() ? "its front matter" : block, YamlBinding.either(allowed));
            case YamlBinding.NotAMapping(String key) -> "%s needs a mapping under %s".formatted(subject, key);
            case YamlBinding.Invalid(String key, Object value, String expected) ->
                    "%s has '%s' in %s; use %s".formatted(subject, value, key, expected);
        });
    }

    private static ConversionService conversions() {
        ApplicationConversionService conversions = new ApplicationConversionService();
        conversions.addConverter(String.class, ReadItem.class, slice -> new ReadItem(slice, null, null));
        return conversions;
    }

    private static String named(AgentId id) {
        return "Agent pack '" + id + "'";
    }

    private static Map<String, Object> block(String key, Object raw) {
        return raw == null ? Map.of() : Map.of(key, raw);
    }

    private String readSystemPrompt(String directory, AgentId id) {
        Resource system = this.resolver.getResource(directory + "system.md");
        if (!system.exists()) {
            throw new IllegalStateException("Agent pack '%s' is missing system.md".formatted(id));
        }
        String prompt = read(system).strip();
        if (prompt.isBlank()) {
            throw new IllegalStateException("Agent pack '%s' has an empty system.md".formatted(id));
        }
        return prompt;
    }

    private Map<SkillId, Skill> loadSkillFiles(String directory) {
        Resource[] resources;
        try {
            resources = this.resolver.getResources(directory.replaceFirst("^classpath:", "classpath*:") + "skills/*.md");
        }
        catch (IOException ex) {
            throw new IllegalStateException("Failed to list skills in " + directory, ex);
        }
        Map<SkillId, Skill> files = new LinkedHashMap<>();
        for (Resource resource : resources) {
            if (!resource.exists() || !resource.isReadable()) {
                continue;
            }
            SkillId skillId = new SkillId(basename(resource));
            FrontMatter.Parsed parsed = FrontMatter.parse(read(resource));
            String title = bind("Skill file %sskills/%s.md".formatted(directory, skillId), parsed.attributes(), "",
                    SkillManifest.class)
                    .map(SkillManifest::title)
                    .map(ClasspathAgentPackLoader::text)
                    .orElse(skillId.value());
            files.put(skillId, new Skill(skillId, title, parsed.body()));
        }
        return Map.copyOf(files);
    }

    private static List<Skill> resolveSkills(AgentId agentId, List<String> requested, Map<SkillId, Skill> files) {
        List<Skill> skills = new ArrayList<>();
        for (String name : requested) {
            SkillId skillId = new SkillId(name);
            Skill skill = files.get(skillId);
            if (skill == null) {
                throw new IllegalStateException(
                        "Agent pack '%s' lists skill '%s' but agents/%s/skills/%s.md is missing".formatted(agentId,
                                skillId, agentId, skillId));
            }
            skills.add(skill);
        }
        for (SkillId fileId : files.keySet()) {
            if (requested.stream().noneMatch(name -> new SkillId(name).equals(fileId))) {
                throw new IllegalStateException(
                        "Agent pack '%s' has unused skill file '%s.md'; list it under skills: or remove it"
                                .formatted(agentId, fileId));
            }
        }
        return List.copyOf(skills);
    }

    private static String directoryOf(Resource manifest) {
        try {
            String url = manifest.getURL().toString();
            int slash = url.lastIndexOf('/');
            String directory = url.substring(0, slash + 1);
            int agents = directory.lastIndexOf("/agents/");
            if (agents < 0) {
                throw new IllegalStateException("Agent manifest is not under /agents/: " + url);
            }
            return CLASSPATH + directory.substring(agents + 1);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not resolve directory for " + manifest, ex);
        }
    }

    private static String basename(Resource resource) {
        String filename = resource.getFilename();
        if (filename == null || !filename.endsWith(".md")) {
            throw new IllegalStateException("Skill resource has no .md filename: " + resource);
        }
        return filename.substring(0, filename.length() - 3);
    }

    static String read(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Failed to read " + resource, ex);
        }
    }

    private static <T> T required(T value, String key, String directory) {
        if (value == null) {
            throw new IllegalStateException("Agent pack at %s is missing '%s' in agent.md".formatted(directory, key));
        }
        return value;
    }

    /** The names a list holds, trimmed, with blank ones dropped. */
    private static List<String> names(List<String> values) {
        return values == null ? List.of()
                : values.stream().map(ClasspathAgentPackLoader::text).filter(name -> name != null).toList();
    }

    /** {@code value} trimmed, or {@code null} when it is blank. */
    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
