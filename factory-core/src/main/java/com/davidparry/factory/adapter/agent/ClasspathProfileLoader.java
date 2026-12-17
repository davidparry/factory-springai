package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.yaml.snakeyaml.Yaml;

import com.davidparry.factory.adapter.yaml.YamlBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.CompiledProfile;
import com.davidparry.factory.domain.agent.ProfileCompiler;
import com.davidparry.factory.domain.agent.ProfileRule;
import com.davidparry.factory.domain.agent.ProfileSource;
import com.davidparry.factory.domain.agent.RuleKind;

/**
 * Reads the profile the factory composes its agents with from the classpath, where git publishes
 * it with the code: the factory's defaults in {@code profiles/factory.yml}, and the overlay of the
 * project the factory serves in {@code profiles/projects/<project>.yml}. Each file is a list of
 * {@code rules}, bound like a pack's front matter, so a key nothing reads is refused rather than
 * ignored. A missing file, a rule that is not whole, and the conflicts {@link ProfileCompiler} finds
 * all fail startup.
 *
 * <pre>
 * rules:
 *   - id: catalog-cites-requirements
 *     kind: hard-constraint
 *     text: Every catalog criterion cites the requirement it covers.
 *     agents: [requirements.catalog]
 *     checks: [catalog-guard]
 * </pre>
 */
public class ClasspathProfileLoader {

    static final String DEFAULTS = "profiles/factory.yml";

    static final String PROJECTS = "profiles/projects/";

    /** A project's name, which names its overlay file, so it reaches no other directory. */
    private static final Pattern PROJECT = Pattern.compile("[a-z0-9]+([.-][a-z0-9]+)*");

    record ProfileFile(List<Rule> rules) {
    }

    record Rule(String id, RuleKind kind, String text, List<String> agents, List<String> checks) {
    }

    private final ResourceLoader resources;

    private final ProfileCompiler compiler;

    public ClasspathProfileLoader(ResourceLoader resources, ProfileCompiler compiler) {
        this.resources = Objects.requireNonNull(resources, "resources");
        this.compiler = Objects.requireNonNull(compiler, "compiler");
    }

    /** The defaults with {@code project}'s overlay laid on them; the defaults alone when it is blank. */
    public CompiledProfile load(String project) {
        ProfileSource defaults = source(DEFAULTS);
        if (project == null || project.isBlank()) {
            return this.compiler.compile(defaults, List.of());
        }
        String name = project.strip();
        if (!PROJECT.matcher(name).matches()) {
            throw new IllegalStateException(
                    "A profile project is lowercase words joined by dots or dashes, such as billing, not '%s'"
                            .formatted(name));
        }
        return this.compiler.compile(defaults, List.of(source(PROJECTS + name + ".yml")));
    }

    private ProfileSource source(String name) {
        Resource resource = this.resources.getResource("classpath:" + name);
        if (!resource.exists()) {
            throw new IllegalStateException("No profile at classpath:" + name);
        }
        ProfileFile file = YamlBinding.bind(parse(name, ClasspathAgentPackLoader.read(resource)), "", ProfileFile.class,
                problem -> refused(name, problem)).orElseGet(() -> new ProfileFile(null));
        List<ProfileRule> rules = new ArrayList<>();
        for (Rule rule : file.rules() == null ? List.<Rule>of() : file.rules()) {
            rules.add(rule(name, rule));
        }
        return new ProfileSource(name, rules);
    }

    private static ProfileRule rule(String name, Rule rule) {
        if (rule.kind() == null) {
            throw new IllegalStateException(
                    "%s has rule '%s' without a kind; use hard-constraint, required-procedure, default or preference"
                            .formatted(name, rule.id()));
        }
        try {
            return new ProfileRule(rule.id(), rule.kind(), rule.text(),
                    names(rule.agents()).stream().map(AgentId::new).toList(),
                    names(rule.checks()).stream().map(CheckId::new).toList());
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException("%s has an invalid rule: %s".formatted(name, ex.getMessage()), ex);
        }
    }

    private static Map<String, Object> parse(String name, String text) {
        return switch (new Yaml().load(text)) {
            case null -> Map.of();
            case Map<?, ?> map -> {
                Map<String, Object> yaml = new LinkedHashMap<>();
                map.forEach((key, value) -> yaml.put(String.valueOf(key), value));
                yield yaml;
            }
            default -> throw new IllegalStateException(name + " must be a YAML mapping with a rules list");
        };
    }

    private static IllegalStateException refused(String name, YamlBinding.Problem problem) {
        return new IllegalStateException(switch (problem) {
            case YamlBinding.Unknown(String block, List<String> keys, List<String> allowed) ->
                    "%s has unknown keys %s in %s; use %s".formatted(name, keys,
                            block.isEmpty() ? "the file" : block, YamlBinding.either(allowed));
            case YamlBinding.NotAMapping(String key) -> "%s needs a mapping under %s".formatted(name, key);
            case YamlBinding.Invalid(String key, Object value, String expected) ->
                    "%s has '%s' in %s; use %s".formatted(name, value, key, expected);
        });
    }

    /** The names a list holds, trimmed, with blank ones dropped. */
    private static List<String> names(List<String> values) {
        return values == null ? List.of()
                : values.stream().filter(value -> !value.isBlank()).map(String::strip).toList();
    }
}
