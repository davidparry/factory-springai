package com.davidparry.factory.admin;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.boot.SpringApplication;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.adapter.memory.FactoryContext;
import com.davidparry.factory.adapter.pass.PriorAnswer;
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
 * Starts the local factory with one judged pass, a memory context and its propositions, so the
 * admin UI can be opened against it. The worker is left off, and the process stays up until it is
 * stopped.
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
                "Narrow the component prompt so a missing acceptance criterion is refused.",
                List.of(new FileEdit("factory-core/src/main/resources/prompts/design.components.jinja", "narrower")),
                "https://github.com/davidparry/factory-springai/pull/1"));
        store.markJudged(pass);

        FactoryContext billing = FactoryContext.empty("product:billing");
        billing.addObject(PriorAnswer.person("Q: How long are invoices kept? A: 90 days"));
        context.getBean(ContextRepository.class).save(billing);
        PropositionRepository propositions = context.getBean(PropositionRepository.class);
        Instant stated = Instant.parse("2026-11-23T12:00:00Z");
        Proposition answer = propositions.save(Proposition.create(UUID.randomUUID().toString(), "product:billing",
                "Invoices are kept for 90 days.", List.of(new EntityMention("How long are invoices kept",
                        "Question", "qa:how long are invoices kept", MentionRole.SUBJECT, Map.of())),
                0.9, 0.0, 0.5, "A person answered run billing", List.of("billing"), stated, stated, stated,
                PropositionStatus.ACTIVE, 0));
        propositions.save(Proposition.create(UUID.randomUUID().toString(), "product:billing",
                "Answers about retention", List.of(), 0.8, 0.0, 0.4, "DICE abstracted the answers", List.of("billing"),
                stated, stated, stated, PropositionStatus.ACTIVE, 1, List.of(answer.getId())));
        Thread.sleep(Long.MAX_VALUE);
    }
}
