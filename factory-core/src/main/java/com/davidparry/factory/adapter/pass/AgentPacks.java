package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternUtils;

import com.davidparry.factory.adapter.yaml.YamlBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.ModelRole;

/**
 * Every agent pack on the classpath, each {@code agents/<pack>/agent.md} with a prompt template at
 * {@code prompts/<id>.jinja}, and a system template at {@code prompts/<id>.system.jinja} when it
 * has one. A pack without an {@code id} or a {@code model-role}, a pack whose template is missing,
 * two packs with one id, and a classpath without any pack all fail startup.
 *
 * <p>Front matter is bound with Boot's binder, so its keys are relaxed the way
 * {@code application.yml}'s are, and a key nothing reads is refused rather than ignored. The
 * {@code human} block, the rules that hold a run for a person, is read by {@link HumanBlock}.
 */
public final class AgentPacks {

    private static final String AGENT_PATTERN = "classpath*:agents/*/agent.md";

    private static final String HUMAN = "human";

    /** What {@code agent.md}'s front matter may set besides {@code human}. */
    record Manifest(String id, ModelRole modelRole, String scope, List<String> tools,
            Map<String, Integer> toolMinimums, LongTermReference longTerm) {
    }

    private final Map<AgentId, AgentPack> packs;

    private AgentPacks(Map<AgentId, AgentPack> packs) {
        this.packs = Map.copyOf(packs);
    }

    /** The packs {@code resourceLoader} finds on the classpath. */
    public static AgentPacks load(ResourceLoader resourceLoader) {
        ResourcePatternResolver resolver = ResourcePatternUtils.getResourcePatternResolver(resourceLoader);
        Resource[] manifests;
        try {
            manifests = resolver.getResources(AGENT_PATTERN);
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Cannot list the agent packs", ex);
        }
        if (manifests.length == 0) {
            throw new IllegalStateException("No agent packs found on the classpath at agents/*/agent.md");
        }
        Map<AgentId, AgentPack> packs = new LinkedHashMap<>();
        for (Resource manifest : manifests) {
            AgentPack pack = pack(manifest, resolver);
            if (packs.putIfAbsent(pack.id(), pack) != null) {
                throw new IllegalStateException("Two agent packs have the id " + pack.id());
            }
        }
        return new AgentPacks(packs);
    }

    /** The pack of {@code id}. */
    public AgentPack pack(AgentId id) {
        AgentPack pack = this.packs.get(id);
        if (pack == null) {
            throw new IllegalStateException("No agent pack has the id " + id);
        }
        return pack;
    }

    /** Every pack, sorted by agent id. */
    public List<AgentPack> all() {
        return this.packs.values().stream().sorted(Comparator.comparing(pack -> pack.id().value())).toList();
    }

    /** The rules each pack sets for holding a run for a person. */
    public HumanRulebook rulebook() {
        Map<AgentId, HumanRules> rules = new LinkedHashMap<>();
        all().forEach(pack -> rules.put(pack.id(), pack.human()));
        return HumanRulebook.of(rules);
    }

    private static AgentPack pack(Resource manifest, ResourcePatternResolver resolver) {
        String where = location(manifest);
        FrontMatter.Parsed parsed;
        try {
            parsed = FrontMatter.parse(manifest.getContentAsString(StandardCharsets.UTF_8));
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Cannot read " + where, ex);
        }
        Map<String, Object> attributes = new LinkedHashMap<>(parsed.attributes());
        Object human = attributes.remove(HUMAN);
        Manifest bound = YamlBinding.bind(attributes, "", Manifest.class,
                problem -> new IllegalStateException(where + ": " + describe(problem)))
                .orElseThrow(() -> new IllegalStateException(where + " has no front matter"));
        if (bound.id() == null || bound.id().isBlank()) {
            throw new IllegalStateException(where + " needs an id");
        }
        if (bound.modelRole() == null) {
            throw new IllegalStateException(where + " needs a model-role: design or decision");
        }
        AgentId id = new AgentId(bound.id());
        if (!resolver.getResource("classpath:prompts/" + id.value() + ".jinja").exists()) {
            throw new IllegalStateException(where + " has no prompt at prompts/" + id.value() + ".jinja");
        }
        boolean system = resolver.getResource("classpath:prompts/" + id.value() + ".system.jinja").exists();
        return new AgentPack(id, bound.modelRole(), bound.scope(), bound.tools(), bound.toolMinimums(),
                bound.longTerm(), HumanBlock.parse(id, human), directory(where), system);
    }

    private static String describe(YamlBinding.Problem problem) {
        return switch (problem) {
            case YamlBinding.Unknown unknown -> "%s has unknown keys %s; use %s".formatted(
                    unknown.block().isEmpty() ? "the front matter" : unknown.block(), unknown.keys(),
                    YamlBinding.either(unknown.allowed()));
            case YamlBinding.NotAMapping mapping -> mapping.key() + " needs a mapping";
            case YamlBinding.Invalid invalid -> "%s is '%s'; use %s".formatted(invalid.key(), invalid.value(),
                    invalid.expected());
        };
    }

    private static String location(Resource manifest) {
        try {
            String url = manifest.getURL().toString();
            int at = url.lastIndexOf("agents/");
            return at < 0 ? url : url.substring(at);
        }
        catch (IOException ex) {
            return manifest.getDescription();
        }
    }

    private static String directory(String location) {
        int slash = location.lastIndexOf('/');
        return slash < 0 ? location : location.substring(0, slash + 1);
    }
}
