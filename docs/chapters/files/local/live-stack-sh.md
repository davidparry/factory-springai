# live-stack.sh

Shell script in `ops/local`. Source: [ops/local/live-stack.sh](../../../../ops/local/live-stack.sh).

## The file

Starts the factory on this machine against real engines and the local Ollama judge, then runs the live admin UI and the Ollama integration tests. It does not use an in-memory board, context, lock, long-term memory, spend, message, archive, or secret backend.

```
ops/local/live-stack.sh    Redis, Kafka, Floci AWS, the jar, the live admin UI, then the Ollama tests
```

Run it after the jar exists: mvn verify -Pall-modules. Ollama must already be listening on 127.0.0.1:11434 with qwen3:8b-q4\_K\_M and qwen3.6:35b-a3b-coding-mtp-q4\_K\_M pulled. This script does not download those weights.

What it starts. Redis 8.6 holds the board, contexts, locks, long-term memory and spend, with append-only on, from ops/local/compose.yaml. Kafka 4.2 carries run messages and board events. Floci, the image TestImages pins, stands in for AWS on 127.0.0.1:4566 and checks SigV4, so the archive and secrets never call Amazon. The jar uses redis, aws and ollama-judge, plus the client and git profiles for the pet-store checkout. Spend is kept on Redis and design uses the local coding model. Unit-test drafts include source files and Cucumber glue, so that agent gets a larger reply and a 131072-token window: half of 65536 left 14128 tokens for the prompt after the reply and tool results were reserved, and a retry note pushed a live call over that ceiling. The factory starts without ANTHROPIC\_API\_KEY. These profiles require an admin token and a run token. The script keeps them in target/live-stack/admin.token and runs.token and does not print them. live-ui.sh reads the admin token. The admin UI is the Vite server live-ui.sh starts on 127.0.0.1:5173, which proxies /api to the factory on 8080. The script leaves Redis, Kafka, Floci and the factory running.

What it runs after that. live-ui.sh submits the pet-adoption requirement, answers intake and workflow gates as needed, and waits for verified workflow delivery. Independently, mvn verify -Pollama runs the \*OllamaIT classes. Those tests boot their own Spring contexts and do not use this script's Redis, Kafka or Floci. Both results are reported, even if the Admin stack fails to start. Either failure makes this script fail.

What it does not run. It does not start Postgres, so the improvement replay stays in the process: that store is memory or jdbc, and jdbc needs Postgres. It does not start the stacks whose board, contexts, locks, long-term memory or spend is the in-process memory backend (local, local-jdbc, local-redis, local-obsidian, local-jdbc-redis, local-jdbc-obsidian, local-redis-obsidian, mix). It does not run FactoryStackE2EIT, which scripts the model. It does not run DesignAnthropicIT or anything that needs ANTHROPIC\_API\_KEY. It does not run the ModelJars in-JVM judge (-Pmodeljars). It does not run CI, a Cloud Foundry foundation, or a real AWS, GCP or Azure account. The screen stays on its phrase list, which is the ollama-judge profile, and is not a stored backend.

## Training

1. What does `live-stack.sh` do?
2. How do you run `live-stack.sh`?
3. Which files name `live-stack.sh`?

### Answers

1. Starts the factory on this machine against real engines and the local Ollama judge, then runs the live admin UI and the Ollama integration tests.
2. `ops/local/live-stack.sh`: Redis, Kafka, Floci AWS, the jar, the live admin UI, then the Ollama tests.
3. [live-ui.sh](live-ui-sh.md).
