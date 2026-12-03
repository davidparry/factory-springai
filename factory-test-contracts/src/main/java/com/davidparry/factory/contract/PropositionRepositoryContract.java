package com.davidparry.factory.contract;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.embabel.agent.rag.service.RetrievableIdentifier;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.core.types.SimilarityResult;
import com.embabel.common.core.types.TextSimilaritySearchRequest;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.testsupport.WordEmbeddings;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every store of DICE propositions must do: keep a proposition whole under its id, file it
 * under its context, find it by what it mentions, its status, its grounding and its level, answer
 * DICE's queries over a context, and delete it; with an embedding model, find propositions by
 * meaning, and without one, by words. Each backend's test extends this class and supplies a
 * repository on a reachable backend through {@link #newPropositions(EmbeddingService)}.
 */
public abstract class PropositionRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    /** A repository on a reachable backend, embedding with {@code embeddings}, or by words only when it is {@code null}. */
    protected abstract PropositionRepository newPropositions(EmbeddingService embeddings);

    @Test
    void keepsAPropositionWholeUnderItsId() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        Proposition kept = Proposition.create(UUID.randomUUID().toString(), unique("product"),
                "Q: Which currency do invoices use? A: Euros.",
                List.of(new EntityMention("Which currency do invoices use?", "Question", "qa:which currency",
                        MentionRole.SUBJECT, Map.of("source", "answer"))),
                1.0, 0.0, 0.8, "A person answered run work-1", List.of("work-1"), NOW, NOW.plusSeconds(60),
                NOW.plusSeconds(120), PropositionStatus.ACTIVE, 0, List.of(), 2, Map.of("work", "work-1"), null, null,
                List.of(), NOW, NOW, true);

        propositions.save(kept);

        assertThat(propositions.findById(kept.getId())).isEqualTo(kept);
        assertThat(propositions.findById(UUID.randomUUID().toString())).isNull();
    }

    @Test
    void replacesWhatItsIdHeld() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String context = unique("product");
        Proposition first = proposition(context, "Invoices are sent monthly.", 0.5, List.of("work-1"));
        Proposition revised = first.withText("Invoices are sent weekly.").withConfidence(0.9);

        propositions.save(first);
        propositions.save(revised);

        assertThat(propositions.findById(first.getId())).isEqualTo(revised);
        assertThat(propositions.findByContextIdValue(context)).containsExactly(revised);
    }

    @Test
    void filesEachPropositionUnderItsContext() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String billing = unique("billing");
        String shipping = unique("shipping");
        Proposition invoices = propositions.save(proposition(billing, "Invoices carry tax.", 0.5, List.of("work-1")));
        Proposition parcels = propositions.save(proposition(shipping, "Parcels ship daily.", 0.5, List.of("work-2")));

        assertThat(propositions.findByContextIdValue(billing)).containsExactly(invoices);
        assertThat(propositions.findByContextIdValue(shipping)).containsExactly(parcels);
        assertThat(propositions.findAll()).contains(invoices, parcels);

        assertThat(propositions.clearByContext(billing)).isEqualTo(1);
        assertThat(propositions.findByContextIdValue(billing)).isEmpty();
        assertThat(propositions.findByContextIdValue(shipping)).containsExactly(parcels);
    }

    @Test
    void findsPropositionsByMentionStatusGroundingAndLevel() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String context = unique("product");
        String entity = "readiness:" + unique("work");
        String chunk = unique("work");
        Proposition verdict = propositions.save(proposition(context, "Requirements were judged ready.", 0.5,
                List.of(chunk), List.of(new EntityMention(chunk, "Requirements", entity, MentionRole.SUBJECT, Map.of())),
                List.of()));
        Proposition stale = propositions.save(proposition(context, "Refunds take a week.", 0.5, List.of("other"))
                .withStatus(PropositionStatus.STALE));
        Proposition summary = propositions.save(proposition(context, "Billing settles on euros.", 0.5, List.of("other"),
                List.of(), List.of(verdict.getId(), stale.getId())));

        assertThat(propositions.findByEntity(new RetrievableIdentifier(entity, "Requirements"))).containsExactly(verdict);
        assertThat(inContext(propositions.findByStatus(PropositionStatus.STALE), context)).containsExactly(stale);
        assertThat(propositions.findByGrounding(chunk)).containsExactly(verdict);
        assertThat(inContext(propositions.findByMinLevel(1), context)).containsExactly(summary);
    }

    @Test
    void answersDiceQueriesOverAContext() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String context = unique("product");
        Proposition answer = propositions.save(proposition(context, "Refunds go to the card.", 0.8, List.of("a")));
        Proposition convention = propositions.save(proposition(context, "Reports are weekly.", 0.7, List.of("b")));
        propositions.save(proposition(context, "Requirements were judged ready.", 0.5, List.of("c")));
        propositions.save(proposition(unique("other"), "Refunds are instant.", 0.9, List.of("d")));

        List<Proposition> important = propositions.query(PropositionQuery.againstContext(context)
                .withMinImportance(0.6)
                .withOrderBy(PropositionQuery.OrderBy.IMPORTANCE_DESC));

        assertThat(important).containsExactly(answer, convention);
        assertThat(propositions.query(PropositionQuery.againstContext(context)
                .withOrderBy(PropositionQuery.OrderBy.IMPORTANCE_DESC)
                .withLimit(1))).containsExactly(answer);
    }

    @Test
    void deletesOneProposition() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String context = unique("product");
        Proposition gone = propositions.save(proposition(context, "Invoices are paper.", 0.5, List.of("a")));
        Proposition kept = propositions.save(proposition(context, "Invoices are emailed.", 0.5, List.of("b")));

        assertThat(propositions.delete(gone.getId())).isTrue();
        assertThat(propositions.delete(gone.getId())).isFalse();
        assertThat(propositions.findById(gone.getId())).isNull();
        assertThat(propositions.findByContextIdValue(context)).containsExactly(kept);
    }

    @Test
    void findsPropositionsByMeaningWithAnEmbeddingModel() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String context = unique("product");
        Proposition refunds = propositions.save(proposition(context, "A refund reverses the invoice.", 0.8, List.of("a")));
        Proposition logins = propositions.save(proposition(context, "A login needs a password.", 0.5, List.of("b")));
        propositions.save(proposition(unique("other"), "A refund reverses the invoice twice.", 0.8, List.of("c")));

        List<SimilarityResult<Proposition>> similar = propositions.findSimilarWithScores(
                TextSimilaritySearchRequest.create("refund an invoice", 0.5, 5), PropositionQuery.againstContext(context));

        assertThat(propositions.getSupportsVector()).isTrue();
        assertThat(similar).extracting(SimilarityResult::getMatch).containsExactly(refunds);
        assertThat(similar.getFirst().getScore()).isGreaterThan(0.9);
        assertThat(propositions.findSimilarWithScores(TextSimilaritySearchRequest.create("password login", 0.5, 5),
                PropositionQuery.againstContext(context).withMinImportance(0.6))).isEmpty();
        assertThat(propositions.findSimilarWithScores(TextSimilaritySearchRequest.create("password login", 0.5, 5),
                PropositionQuery.againstContext(context))).extracting(SimilarityResult::getMatch).containsExactly(logins);
    }

    @Test
    void searchesByWordsWithoutAnEmbeddingModel() {
        PropositionRepository propositions = newPropositions(null);
        String context = unique("product");
        Proposition refunds = propositions.save(proposition(context, "A refund reverses the invoice.", 0.8, List.of("a")));
        propositions.save(proposition(context, "A login needs a password.", 0.5, List.of("b")));

        assertThat(propositions.getSupportsVector()).isFalse();
        assertThat(propositions.findSimilarWithScores(TextSimilaritySearchRequest.create("refund", 0.0, 5),
                PropositionQuery.againstContext(context))).isEmpty();
        assertThat(propositions.keywordOverlap(PropositionQuery.againstContext(context), List.of("refund"), 5))
                .containsExactly(refunds);
    }

    private static Proposition proposition(String context, String text, double importance, List<String> grounding) {
        return proposition(context, text, importance, grounding, List.of(), List.of());
    }

    /** A proposition abstracted from {@code sources} is a level above them; one with none is level 0. */
    private static Proposition proposition(String context, String text, double importance, List<String> grounding,
            List<EntityMention> mentions, List<String> sources) {
        Instant created = NOW.minus(1, ChronoUnit.DAYS);
        return Proposition.create(UUID.randomUUID().toString(), context, text, mentions, 0.9, 0.0, importance,
                "contract", grounding, created, created, created, PropositionStatus.ACTIVE, sources.isEmpty() ? 0 : 1,
                sources, 0, Map.of(), null, null, List.of(), created, created, false);
    }

    private static List<Proposition> inContext(List<Proposition> propositions, String context) {
        return propositions.stream().filter(proposition -> context.equals(proposition.getContextIdValue())).toList();
    }
}
