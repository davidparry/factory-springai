package com.davidparry.factory.adapter.llm;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.PromptCache;

/**
 * The provider, model, sampling keys and model keys one layer of model configuration sets. Every key
 * is optional in a layer. An agent's settings merge three layers, lowest first: its category's
 * default ({@code factory.models.<category>}), its pack's {@code llm} block, and this environment's
 * {@code factory.models.agents.[id]}. A higher layer wins key by key.
 *
 * <p>Sampling keys ({@code temperature}, {@code top-p}, {@code top-k}, {@code seed}) describe the
 * agent's task, so they carry over when a higher layer switches model. Model keys
 * ({@code max-tokens}, {@code effort}, {@code num-ctx}, {@code think}, {@code prompt-cache},
 * {@code prompt-cache-ttl}) describe one model, so a layer that changes the provider or the model
 * drops the model keys below it: Claude's effort never lands on an Ollama model.
 */
public record ModelSettings(ModelProvider provider, String model, Double temperature, Double topP, Integer topK,
        Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache,
        String promptCacheTtl) {

    static final List<String> SAMPLING_KEYS = List.of("temperature", "top-p", "top-k", "seed");

    static final List<String> MODEL_KEYS = List.of("max-tokens", "effort", "num-ctx", "think", "prompt-cache",
            "prompt-cache-ttl");

    /** What decision agents may set nowhere: their temperature is pinned to 0 so verdicts reproduce. */
    static final List<String> JUDGE_PINNED_KEYS = List.of("temperature", "top-p", "top-k");

    private static final ModelSettings NONE = new ModelSettings(null, null, null, null, null, null, null, null, null,
            null, null, null);

    public ModelSettings {
        model = model == null || model.isBlank() ? null : model.trim();
        effort = effort == null || effort.isBlank() ? null : effort.trim();
        promptCacheTtl = promptCacheTtl == null || promptCacheTtl.isBlank() ? null : promptCacheTtl.trim();
    }

    public static ModelSettings of(ModelProvider provider, String model) {
        return new ModelSettings(provider, model, null, null, null, null, null, null, null, null, null, null);
    }

    /**
     * A pack's {@code llm} block, or {@code null} when it sets nothing. The domain keeps the
     * provider as a name, so it is checked here.
     */
    public static ModelSettings fromPack(AgentId agent, LlmOptions llm) {
        if (llm == null || llm.isEmpty()) {
            return null;
        }
        ModelProvider provider = null;
        if (llm.provider() != null) {
            try {
                provider = ModelProvider.valueOf(llm.provider().toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException ex) {
                throw new IllegalStateException("%s is '%s'; use %s"
                        .formatted(Layer.pack(agent, NONE).key("provider"), llm.provider(), providerNames()), ex);
            }
        }
        return new ModelSettings(provider, llm.model(), llm.temperature(), llm.topP(), llm.topK(), llm.seed(),
                llm.maxTokens(), llm.effort(), llm.numCtx(), llm.think(), llm.promptCache(), llm.promptCacheTtl());
    }

    /**
     * Merges {@code layers}, lowest first. Fails naming the key when a decision agent is given a
     * {@code temperature}, {@code top-p} or {@code top-k}, or when a layer switches provider without
     * naming a model, and naming the first layer when the merged layers set no provider or no model.
     */
    public static Merged merge(ModelRole role, List<Layer> layers) {
        Objects.requireNonNull(role, "role");
        if (layers.isEmpty()) {
            throw new IllegalArgumentException("Model settings need at least one layer");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        Map<String, String> sources = new LinkedHashMap<>();
        for (Layer layer : layers) {
            if (role == ModelRole.DECISION) {
                refuseJudgeSampling(layer);
            }
            apply(values, sources, layer);
        }
        Layer base = layers.getFirst();
        if (values.get("provider") == null || values.get("model") == null) {
            throw new IllegalStateException("%s needs both a provider and a model".formatted(base.name()));
        }
        return new Merged(role, fromValues(values), sources);
    }

    private static void refuseJudgeSampling(Layer layer) {
        for (String key : JUDGE_PINNED_KEYS) {
            if (layer.settings().get(key) != null) {
                throw new IllegalStateException(
                        "%s is set, but decision agents run at temperature 0 so their verdicts reproduce; remove it"
                                .formatted(layer.key(key)));
            }
        }
    }

    private static void apply(Map<String, Object> values, Map<String, String> sources, Layer layer) {
        ModelSettings settings = layer.settings();
        Object provider = values.get("provider");
        boolean newProvider = settings.provider() != null && settings.provider() != provider;
        if (newProvider && settings.model() == null && provider != null) {
            throw new IllegalStateException("%s switches the provider to %s but names no model; set %s too".formatted(
                    layer.key("provider"), settings.provider().name().toLowerCase(Locale.ROOT), layer.key("model")));
        }
        if (newProvider || (settings.model() != null && !settings.model().equals(values.get("model")))) {
            MODEL_KEYS.forEach(key -> {
                values.remove(key);
                sources.remove(key);
            });
        }
        settings.values().forEach((key, value) -> {
            values.put(key, value);
            sources.put(key, layer.key(key));
        });
    }

    /** The keys this layer sets, by configuration name, in a fixed order. */
    Map<String, Object> values() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String key : List.of("provider", "model", "temperature", "top-p", "top-k", "seed", "max-tokens",
                "effort", "num-ctx", "think", "prompt-cache", "prompt-cache-ttl")) {
            Object value = get(key);
            if (value != null) {
                values.put(key, value);
            }
        }
        return values;
    }

    Object get(String key) {
        return switch (key) {
            case "provider" -> this.provider;
            case "model" -> this.model;
            case "temperature" -> this.temperature;
            case "top-p" -> this.topP;
            case "top-k" -> this.topK;
            case "seed" -> this.seed;
            case "max-tokens" -> this.maxTokens;
            case "effort" -> this.effort;
            case "num-ctx" -> this.numCtx;
            case "think" -> this.think;
            case "prompt-cache" -> this.promptCache;
            case "prompt-cache-ttl" -> this.promptCacheTtl;
            default -> throw new IllegalArgumentException("Unknown model key " + key);
        };
    }

    private static ModelSettings fromValues(Map<String, Object> values) {
        return new ModelSettings((ModelProvider) values.get("provider"), (String) values.get("model"),
                (Double) values.get("temperature"), (Double) values.get("top-p"), (Integer) values.get("top-k"),
                (Integer) values.get("seed"), (Integer) values.get("max-tokens"), (String) values.get("effort"),
                (Integer) values.get("num-ctx"), (Boolean) values.get("think"),
                (PromptCache) values.get("prompt-cache"), (String) values.get("prompt-cache-ttl"));
    }

    /** "anthropic, modeljars, ollama or openai": every provider, the way a pack names it. */
    private static String providerNames() {
        List<String> names = Arrays.stream(ModelProvider.values()).map(provider -> provider.name().toLowerCase(Locale.ROOT))
                .sorted().toList();
        return names.size() == 1 ? names.getFirst()
                : String.join(", ", names.subList(0, names.size() - 1)) + " or " + names.getLast();
    }

    /**
     * One layer and where it lives, so {@code key("max-tokens")} is the configuration key to fix,
     * such as {@code factory.models.agents.[design.components].max-tokens}.
     */
    public record Layer(String name, String prefix, String suffix, ModelSettings settings) {

        public Layer {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(prefix, "prefix");
            Objects.requireNonNull(suffix, "suffix");
            settings = settings == null ? NONE : settings;
        }

        /** {@code factory.models.<category>}. */
        public static Layer category(ModelRole role, ModelSettings settings) {
            return yaml("factory.models." + role.name().toLowerCase(Locale.ROOT), settings);
        }

        /** A layer bound from YAML under {@code path}. */
        public static Layer yaml(String path, ModelSettings settings) {
            return new Layer(path, path + ".", "", settings);
        }

        /** The {@code llm} block of the agent's {@code agent.md}. */
        public static Layer pack(AgentId agent, ModelSettings settings) {
            String where = " in agent pack '%s'".formatted(agent.value());
            return new Layer("llm" + where, "llm.", where, settings);
        }

        public String key(String key) {
            return this.prefix + key + this.suffix;
        }

        /** The model and its model keys only, for using this layer's model as a fallback. */
        Layer withoutSampling() {
            ModelSettings s = this.settings;
            return new Layer(this.name, this.prefix, this.suffix, new ModelSettings(s.provider(), s.model(), null, null,
                    null, null, s.maxTokens(), s.effort(), s.numCtx(), s.think(), s.promptCache(),
                    s.promptCacheTtl()));
        }
    }

    /**
     * Settings merged from their layers. {@code sources} maps each key that was set to the full
     * configuration key that set it.
     */
    public record Merged(ModelRole role, ModelSettings settings, Map<String, String> sources) {

        public Merged {
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(settings, "settings");
            sources = Map.copyOf(sources);
        }

        /** The configuration key that set {@code key}, or where the category would set it. */
        public String keyOf(String key) {
            String source = this.sources.get(key);
            return source != null ? source : Layer.category(this.role, NONE).key(key);
        }

        /**
         * The same agent on a fallback model: its own sampling keys, with the fallback's provider,
         * model and model keys. A fallback sets no sampling of its own.
         */
        public Merged fallbackTo(Layer fallback) {
            ModelSettings target = fallback.settings();
            if (target.provider() == null || target.model() == null) {
                throw new IllegalStateException("%s needs both a provider and a model".formatted(fallback.name()));
            }
            for (String key : SAMPLING_KEYS) {
                if (target.get(key) != null) {
                    throw new IllegalStateException(
                            "%s is set, but a fallback runs with the agent's own sampling keys; remove it"
                                    .formatted(fallback.key(key)));
                }
            }
            Map<String, Object> values = this.settings.values();
            Map<String, String> sources = new LinkedHashMap<>(this.sources);
            apply(values, sources, fallback);
            return new Merged(this.role, fromValues(values), sources);
        }
    }
}
