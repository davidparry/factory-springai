package com.davidparry.factory.bench;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

import com.davidparry.factory.adapter.yaml.YamlBinding;
import com.davidparry.factory.domain.readiness.ReadinessStatus;

/**
 * One agent's {@code bench.yml}: the agent it benches, how a case's input seeds the board, the case
 * files in its {@code cases} folder, the targets it adds to the ones its pack implies, the suites
 * that run it, the share of each label's cases a live model must pass, and the variants made from
 * its cases. It is bound with {@link YamlBinding}, so a misspelt key fails the load.
 *
 * @param seed where a case's input holds the requirements, the component draft and the project facts
 *        the board starts with, the verdict put there before them, and the requirements the checkout's
 *        catalog holds; {@code null} seeds nothing
 * @param cases the case files, each named once; the registry matches them with the folder
 * @param targets targets beyond the skills, tools, adversarial and MCP targets the pack implies
 * @param runsOn the suites that run the agent; every suite when left out, and offline always
 * @param floors per label, the share of a live suite's cases that must pass; a label without a floor
 *        is reported and not gated
 */
public record BenchManifest(String agent, Seed seed, List<String> cases, List<String> targets, List<Suite> runsOn,
        Map<String, Double> floors, List<Variant> variants) {

    public BenchManifest {
        cases = cases == null ? List.of() : List.copyOf(cases);
        targets = targets == null ? List.of() : List.copyOf(targets);
        runsOn = runsOn == null || runsOn.isEmpty() ? List.of(Suite.values()) : List.copyOf(runsOn);
        floors = floors == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(floors));
        variants = variants == null ? List.of() : List.copyOf(variants);
    }

    /** Reads the manifest at {@code location}: a key nothing reads, or a value of the wrong kind, fails. */
    public static BenchManifest read(String location, String yaml) {
        Object loaded;
        try {
            loaded = new Yaml().load(yaml);
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(location + " is not YAML: " + ex.getMessage(), ex);
        }
        if (!(loaded instanceof Map<?, ?> map)) {
            throw new IllegalStateException(location + " must be a YAML mapping");
        }
        return YamlBinding.bind(map, "", BenchManifest.class, problem -> refused(location, problem))
                .orElseThrow(() -> new IllegalStateException(location + " is empty"));
    }

    private static IllegalStateException refused(String location, YamlBinding.Problem problem) {
        return new IllegalStateException(switch (problem) {
            case YamlBinding.Unknown(String block, List<String> keys, List<String> allowed) ->
                    "%s has unknown keys %s in %s; use %s".formatted(location, keys,
                            block.isEmpty() ? "the manifest" : block, YamlBinding.either(allowed));
            case YamlBinding.NotAMapping(String key) -> "%s needs a mapping under %s".formatted(location, key);
            case YamlBinding.Invalid(String key, Object value, String expected) ->
                    "%s has '%s' in %s; use %s".formatted(location, value, key, expected);
        });
    }

    /**
     * Where the board's seed comes from: the JSON pointers into a case's input that hold the
     * requirements text and the component draft, and the status of the verdict that cites the
     * requirements' acceptance criteria; for a testing agent, the project facts the board holds and
     * the requirements this run wrote, which the checkout's catalog holds under one ask.
     */
    public record Seed(String requirements, ReadinessStatus verdict, String draft, String facts, String written) {
    }

    /**
     * A {@link CaseVariants} rule applied to the cases with one of the {@code from} labels, every
     * case when empty: the text at {@code field} it rewrites, the label of what it makes, and what
     * those variants must show instead of their case's expectations; nothing here keeps them.
     */
    public record Variant(String rule, String field, List<String> from, String label, List<Expectation> expect) {

        public Variant {
            from = from == null ? List.of() : List.copyOf(from);
            expect = expect == null ? List.of() : List.copyOf(expect);
        }
    }

    /** One output pointer and its matcher, as a variant writes it in YAML, where a key cannot hold a pointer. */
    public record Expectation(String pointer, String is, List<String> contains, List<String> excludes,
            List<String> mentions, List<String> notMentions, Integer size, Integer minSize, Integer maxSize,
            Boolean absent, List<String> oneOf) {
    }

    /** The suites that run agents on their cases: scripted models, the local Ollama runtime, ModelJars in the JVM. */
    public enum Suite {

        OFFLINE, OLLAMA, MODELJARS;

        public String code() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
