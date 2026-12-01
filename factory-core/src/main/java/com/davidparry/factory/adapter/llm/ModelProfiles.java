package com.davidparry.factory.adapter.llm;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.core.io.Resource;
import org.yaml.snakeyaml.Yaml;

import com.davidparry.factory.adapter.yaml.YamlBinding;
import com.davidparry.factory.domain.model.ModelProfile;

/**
 * The profile of every model a role may run on: seeds from {@code models/profiles.yml}, with
 * {@code factory.models.profiles} overriding them field by field. Each seed binds onto
 * {@link ModelProfileOverride} as an override does, so both take the same keys and values.
 */
public final class ModelProfiles {

    public static final String SEEDS = "classpath:models/profiles.yml";

    private final Map<String, ModelProfile> profiles;

    public ModelProfiles(Map<String, ModelProfile> profiles) {
        this.profiles = Map.copyOf(profiles);
    }

    public static ModelProfiles load(Resource seeds, Map<String, ModelProfileOverride> overrides) {
        return merge(readSeeds(seeds), overrides);
    }

    static ModelProfiles merge(Map<String, ModelProfileOverride> seeds, Map<String, ModelProfileOverride> overrides) {
        Map<String, ModelProfile> merged = new LinkedHashMap<>();
        seeds.forEach((model, seed) -> merged.put(model, seed.toProfile(model, "models/profiles.yml")));
        if (overrides != null) {
            overrides.forEach((model, override) -> {
                ModelProfile seeded = merged.get(model);
                merged.put(model, seeded != null ? override.applyTo(seeded)
                        : override.toProfile(model, "factory.models.profiles"));
            });
        }
        return new ModelProfiles(merged);
    }

    public Optional<ModelProfile> find(String model) {
        return Optional.ofNullable(this.profiles.get(model));
    }

    public ModelProfile require(String model) {
        ModelProfile profile = this.profiles.get(model);
        if (profile == null) {
            throw new IllegalStateException(
                    "Model '%s' has no profile, so its window is unknown. Add it to models/profiles.yml or under factory.models.profiles.[%s]; profiled models are %s"
                            .formatted(model, model, models()));
        }
        return profile;
    }

    public Set<String> models() {
        return new TreeMap<>(this.profiles).keySet();
    }

    private static Map<String, ModelProfileOverride> readSeeds(Resource seeds) {
        if (!seeds.exists()) {
            throw new IllegalStateException("Model profile seeds are missing: " + seeds);
        }
        Object loaded;
        try (InputStream in = seeds.getInputStream()) {
            loaded = new Yaml().load(in);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Failed to read model profile seeds " + seeds, ex);
        }
        if (loaded == null) {
            return Map.of();
        }
        if (!(loaded instanceof Map<?, ?> entries)) {
            throw new IllegalStateException("Model profile seeds must be a YAML mapping of model id to profile");
        }
        Map<String, ModelProfileOverride> parsed = new LinkedHashMap<>();
        entries.forEach((key, value) -> {
            String model = String.valueOf(key);
            if (!(value instanceof Map<?, ?> fields)) {
                throw new IllegalStateException("The profile for model '%s' must be a YAML mapping".formatted(model));
            }
            parsed.put(model, YamlBinding.bind(fields, "", ModelProfileOverride.class, problem -> refused(model, problem))
                    .orElseGet(ModelProfileOverride::none));
        });
        return parsed;
    }

    private static IllegalStateException refused(String model, YamlBinding.Problem problem) {
        return new IllegalStateException(switch (problem) {
            case YamlBinding.Unknown(String block, List<String> keys, List<String> allowed) ->
                    "The profile for model '%s' has unknown keys %s; use %s".formatted(model, keys,
                            YamlBinding.either(allowed));
            case YamlBinding.NotAMapping(String key) ->
                    "The profile for model '%s' needs a mapping under %s".formatted(model, key);
            case YamlBinding.Invalid(String key, Object value, String expected) ->
                    "The profile for model '%s' needs %s for %s, not '%s'".formatted(model, expected, key, value);
        });
    }
}
