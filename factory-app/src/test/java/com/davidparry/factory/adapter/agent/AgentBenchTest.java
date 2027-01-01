package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Import;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.bench.AgentBenchSuite;
import com.davidparry.factory.bench.AgentCase;
import com.davidparry.factory.bench.BenchConfig;
import com.davidparry.factory.bench.BenchEntry;
import com.davidparry.factory.bench.BenchManifest;
import com.davidparry.factory.bench.CaseChecks;
import com.davidparry.factory.bench.CatalogScripts;
import com.davidparry.factory.bench.Recordings;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;

/**
 * The agent bench offline: every registered agent on its cases and their variants, with scripted
 * models behind both providers, so each case's data, its checks and the agent's wiring are proven
 * without a model. A case with a recording replays it in place of its script, and fails when the
 * recording is stale.
 */
@Import({ BenchConfig.class, ScriptedModels.class })
class AgentBenchTest extends AgentBenchSuite {

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel anthropic;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel ollama;

    @Override
    protected BenchManifest.Suite suite() {
        return BenchManifest.Suite.OFFLINE;
    }

    @Override
    protected AgentCase prepare(BenchEntry entry, AgentCase run) {
        AgentCase scripted = recording(entry, run).map(found -> Recordings.replaying(entry, run, found)).orElse(run);
        if (entry.runner() == BenchEntry.Runner.CATALOG && !entry.computed()) {
            CatalogScripts.load(this.registry, entry, scripted, models());
        }
        else {
            models().values().forEach(ScriptedChatModel::reset);
        }
        return scripted;
    }

    @Override
    protected List<String> leftovers(BenchEntry entry, AgentCase run) {
        return CatalogScripts.leftovers(models());
    }

    @Override
    protected List<CaseChecks.Check> extraChecks(BenchEntry entry, AgentCase run) {
        return recording(entry, run).map(found -> {
            boolean current = found.hash().equals(Recordings.hash(entry, run));
            return List.of(new CaseChecks.Check("recording", CaseChecks.Kind.HARD, current, current ? ""
                    : found.location() + " was recorded for another pack or case; record it again with "
                            + "-Dbench.record=true, or delete it"));
        }).orElse(List.of());
    }

    private Optional<Recordings.Recording> recording(BenchEntry entry, AgentCase run) {
        return Recordings.find(this.registry.root(), entry, run);
    }

    private Map<ModelProvider, ScriptedChatModel> models() {
        return Map.of(ModelProvider.ANTHROPIC, this.anthropic, ModelProvider.OLLAMA, this.ollama);
    }
}
