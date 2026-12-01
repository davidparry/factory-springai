package com.davidparry.factory.admin;

import java.time.Instant;
import java.util.List;

import org.springframework.boot.SpringApplication;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Starts the local factory with one judged pass so the admin UI can be opened against it. The
 * worker is left off, and the process stays up until it is stopped.
 */
public final class AdminPreview {

    private AdminPreview() {
    }

    public static void main(String[] args) throws InterruptedException {
        var context = SpringApplication.run(FactoryApplication.class, args);
        ImprovementStore store = context.getBean(ImprovementStore.class);
        var pass = store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        store.append(pass, new TurnDraft(null, null, null, null, TurnKind.SCREEN, "cached: false\noutcome: allowed"));
        store.append(pass, new TurnDraft("readiness", 1, null, null, TurnKind.PACK, "judge the requirements"));
        store.append(pass, new TurnDraft("readiness", 1, null, "decision", TurnKind.MODEL, "the requirements"));
        store.finish(pass, RunStatus.COMPLETED, "tokens=3");
        store.saveJudgment(pass, new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION,
                "Ask one question about the currency before calling the requirement ready.", List.of(), null));
        store.saveJudgment(pass, new Judgment("design.components", Verdict.MISSED, ChangeKind.CODE,
                "Narrow the component pack so a missing acceptance criterion is refused.",
                List.of(new FileEdit("agents/design.components/system.md", "narrower")),
                "https://github.com/davidparry/factory-springai/pull/1"));
        store.markJudged(pass);

        WorkId work = new WorkId("billing");
        var codec = context.getBean(com.davidparry.factory.domain.memory.MemoryCodec.class);
        var boards = context.getBean(com.davidparry.factory.domain.memory.MemoryStore.class);
        var contexts = context.getBean(com.davidparry.factory.domain.memory.ContextRepository.class);
        var propositions = context.getBean(com.davidparry.factory.domain.longterm.PropositionRepository.class);
        boards.append(work, 0, com.davidparry.factory.domain.memory.Producer.human(),
                List.of(codec.entry(com.davidparry.factory.domain.memory.MemoryId.REQUIREMENTS, "Must do X.")));
        boards.append(work, boards.head(work), com.davidparry.factory.domain.memory.Producer.source("coordinator"),
                List.of(codec.entry(com.davidparry.factory.domain.memory.MemoryId.RUN_STATUS,
                        new com.davidparry.factory.domain.run.RunState(RunStatus.COMPLETED, null, null,
                                List.of("product:billing"), 1_000, 2_000, 128, 1))));
        var memoryContext = contexts.createWithId(new com.davidparry.factory.domain.memory.ContextId("product:billing"));
        memoryContext.add(new com.davidparry.factory.domain.memory.ContextEntry(
                com.davidparry.factory.domain.memory.MemoryId.PRIOR_QA, "String", "90 days", "human:human", 1));
        contexts.save(memoryContext);
        var stated = Instant.parse("2026-11-23T12:00:00Z");
        var contextId = new com.davidparry.factory.domain.memory.ContextId("product:billing");
        propositions.save(com.davidparry.factory.domain.longterm.Proposition.stated(contextId, "retention",
                "Keep it 90 days", com.davidparry.factory.domain.longterm.KnowledgeType.EPISODIC, 0.9, 0.5, 0, false,
                null, "agent:readiness", stated));
        propositions.save(com.davidparry.factory.domain.longterm.Proposition.stated(contextId, "summary:procedural",
                "Answers about retention", com.davidparry.factory.domain.longterm.KnowledgeType.PROCEDURAL, 0.8, 0.4, 0,
                false, null, "agent:readiness", stated).withLevel(1));
        Thread.sleep(Long.MAX_VALUE);
    }
}
