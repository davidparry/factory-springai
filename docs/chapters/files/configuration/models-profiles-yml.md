# models/profiles.yml

YAML file in `factory-core`. Source: [factory-core/src/main/resources/models/profiles.yml](../../../../factory-core/src/main/resources/models/profiles.yml).

## The file

What each model can hold and accept. factory.models.profiles.\<model-id> overrides any field, and a model with no entry here must be described there in full. Every role's model needs a profile, or startup fails.

```
context-window                 tokens the provider serves (input and output together)
max-output-tokens              the provider's output limit; a role's max-tokens must fit inside it
num-ctx                        Ollama and modeljars: the window a model runs with, which caps context-window
fill-ratio                     share of the window one call may fill (default 0.5 when no cap is set)
max-prompt-tokens              hard cap on prompt plus reserved output; the tighter of the two wins
token-multiplier               correction applied to the local o200k estimate for this model's tokenizer
sampling                       whether temperature, top-p and top-k are accepted
thinking                       none, optional, adaptive or always
native-structured-output       send the JSON schema to the provider instead of format instructions
deprecated                     warn at startup when a role uses it
input-usd-per-mtok             US dollars per million prompt tokens; 0 for a model run locally
output-usd-per-mtok            US dollars per million completion tokens; set both prices or neither
cache-read-usd-per-mtok        US dollars per million prompt tokens read from the provider's prompt cache
cache-write-usd-per-mtok       US dollars per million prompt tokens written to it for its default lifetime
cache-write-long-usd-per-mtok  the same for the longer lifetime a request can ask for, as prompt-cache-ttl: 1h
digest                         Ollama and modeljars: the build the name must serve, as sha256:<64 hex digits>
```

native-structured-output stays off until a live suite has passed with it on for that model. Prices are list prices, before batch discounts. A cache price left out is the input price, so a model whose provider caches needs its own for cached calls to be costed right; startup refuses prompt-cache on a priced model without them. A model without prices is costed at nothing, sorts last for a cheapest category and cannot carry a factory.models.cost-budgets or agent-cost-budgets entry.

Models are named by the snapshot or build they are, never by an alias the provider can move. Anthropic's ids are snapshots; on a model's first call the limits check disables one the Models API resolves to another id. OpenAI's dated id is the snapshot behind its alias. An Ollama tag is a pointer the registry can move, so each Ollama model names the most specific tag the registry publishes and pins its digest: the one Ollama's /api/tags reports, whose first 12 digits ollama list shows as its ID. A model whose local build differs from its pin is disabled until the pinned build is pulled, or the live suite passes on the new one and it is pinned here. Startup fails for an Ollama model without a digest, without a tag, or tagged latest.

A modeljars model is named by the full Maven coordinate of its marker JAR, group:artifact:version, which factory-modeljars packages. The marker pins the GGUF file it downloads by SHA-256, and digest is that SHA-256. Startup fails for a modeljars model whose digest is missing or another, or that has no num-ctx, because num-ctx sizes the KV cache the model opens with.

Keys:

- `claude-sonnet-5-5`
- `gpt-6.1-sol`: Current OpenAI snapshot for coding and review.
- `qwen3:4b-instruct-2507-q4_K_M`
- `qwen3:4b-thinking-2507-q4_K_M`
- `qwen3:8b-q4_K_M`: The judge the cloudfoundry and ollama-judge profiles run: Ollama's build of the Qwen3 8B that ModelJars runs inside the JVM, which passed the golden set on Ollama too (ReviewOllamaIT).
- `qwen3.6:35b-a3b-nvfp4`: The live suite's default judge (ReviewOllamaIT).
- `qwen3.6:35b-a3b-coding-mtp-q4_K_M`: The design fallback, and the live suite's default design model.
- `org.modeljars.huggingface:unsloth.qwen3.5-4b-gguf.q4_k_m:3.5.0-q4_k_m.2`: Judge candidates that ModelJars runs inside the JVM, on the CPU, in every build but one with -Dwithout-modeljars.
- `org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3`
- `org.modeljars.huggingface:qwen.qwen3-1.7b-gguf.q8_0:3.0.0-q8_0.2`
- `org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0:3.0.0-q4_0.1`: Too small to judge.

## Training

1. What is `models/profiles.yml` for?
2. Which top-level keys does `models/profiles.yml` set?
3. Which files name `models/profiles.yml`?

### Answers

1. What each model can hold and accept.
2. `claude-sonnet-5-5`, `gpt-6.1-sol`, `qwen3:4b-instruct-2507-q4_K_M`, `qwen3:4b-thinking-2507-q4_K_M`, `qwen3:8b-q4_K_M`, `qwen3.6:35b-a3b-nvfp4`, `qwen3.6:35b-a3b-coding-mtp-q4_K_M`, `org.modeljars.huggingface:unsloth.qwen3.5-4b-gguf.q4_k_m:3.5.0-q4_k_m.2`, `org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3`, `org.modeljars.huggingface:qwen.qwen3-1.7b-gguf.q8_0:3.0.0-q8_0.2`, `org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0:3.0.0-q4_0.1`.
3. [AgentCostBudget](../../adapter/llm/AgentCostBudget.md), [ChatModelConfig](../../config/ChatModelConfig.md), [CostBudget](../../adapter/llm/CostBudget.md), [GuardedChatClientFactoryTest](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/GuardedChatClientFactoryTest.java), [ModelJarsScreenModel](../../adapter/modeljars/ModelJarsScreenModel.md), [ModelJarsSupport](../../adapter/modeljars/ModelJarsSupport.md), [ModelJarsSupportTest](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsSupportTest.java), [ModelLimitsVerifier](../../adapter/llm/ModelLimitsVerifier.md) and 12 more.
