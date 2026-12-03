package com.davidparry.factory.adapter.longterm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.embabel.agent.rag.service.RetrievableIdentifier;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.ai.model.PricingModel;
import com.embabel.common.core.types.SimilarityResult;
import com.embabel.common.core.types.TextSimilaritySearchRequest;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionStatus;
import com.embabel.dice.proposition.PropositionStoreType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StoredPropositionRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    @Test
    void keepsPropositionsByIdAndContextAndFindsThemByWhatTheyHold() {
        Rows propositions = new Rows(new Counts());
        String entity = "readiness:work-1";
        Proposition verdict = propositions.save(proposition("billing", "Invoices carry tax.", 0.8, List.of("work-1"),
                List.of(new EntityMention("work-1", "Requirements", entity, MentionRole.SUBJECT, Map.of()))));
        Proposition stale = propositions.save(proposition("billing", "Refunds take a week.", 0.4, List.of("work-2"),
                List.of()).withStatus(PropositionStatus.STALE));
        Proposition elsewhere = propositions.save(Proposition.create(UUID.randomUUID().toString(), "shipping",
                "Parcels ship daily.", List.of(), 0.9, 0.0, 0.6, "test", List.of("x"), NOW, NOW, NOW,
                PropositionStatus.ACTIVE, 1, List.of(verdict.getId())));

        assertThat(propositions.getStoreType()).isEqualTo(PropositionStoreType.STORED);
        assertThat(propositions.getLuceneSyntaxNotes()).isEqualTo("no lucene support");
        assertThat(propositions.count()).isEqualTo(3);
        assertThat(propositions.findById(verdict.getId())).isEqualTo(verdict);
        assertThat(propositions.findById("missing")).isNull();
        assertThat(propositions.findAll()).containsExactly(verdict, stale, elsewhere);
        assertThat(propositions.findByContextIdValue("billing")).containsExactly(verdict, stale);
        assertThat(propositions.findByEntity(new RetrievableIdentifier(entity, "Requirements")))
                .containsExactly(verdict);
        assertThat(propositions.findByStatus(PropositionStatus.STALE)).containsExactly(stale);
        assertThat(propositions.findByGrounding("work-1")).containsExactly(verdict);
        assertThat(propositions.findByMinLevel(1)).containsExactly(elsewhere);
        assertThat(propositions.query(PropositionQuery.againstContext("billing").withMinImportance(0.5)))
                .containsExactly(verdict);
        assertThat(propositions.query(PropositionQuery.mentioningEntity(entity))).as("across every context")
                .containsExactly(verdict);

        assertThat(propositions.delete(stale.getId())).isTrue();
        assertThat(propositions.delete(stale.getId())).isFalse();
        assertThat(propositions.count()).isEqualTo(2);
    }

    @Test
    void searchesByMeaningOverAContextAndEmbedsEachTextOnce() {
        Counts counts = new Counts();
        Rows propositions = new Rows(counts);
        Proposition refunds = propositions.save(proposition("billing", "A refund reverses the invoice.", 0.8,
                List.of("a"), List.of()));
        propositions.save(proposition("billing", "A login needs a password.", 0.3, List.of("b"), List.of()));
        Proposition elsewhere = propositions.save(proposition("shipping", "A refund ships back.", 0.8, List.of("c"),
                List.of()));

        TextSimilaritySearchRequest refund = TextSimilaritySearchRequest.create("refund the invoice", 0.5, 5);

        assertThat(propositions.getSupportsVector()).isTrue();
        assertThat(propositions.findSimilarWithScores(refund)).extracting(SimilarityResult::getMatch)
                .containsExactly(refunds, elsewhere);
        assertThat(propositions.findSimilarWithScores(refund, PropositionQuery.againstContext("billing")))
                .extracting(SimilarityResult::getMatch).containsExactly(refunds);
        assertThat(propositions.findSimilarWithScores(TextSimilaritySearchRequest.create("password", 0.5, 5),
                PropositionQuery.againstContext("billing").withMinImportance(0.5))).isEmpty();
        propositions.findSimilarWithScores(refund);
        assertThat(counts.embedded).as("each text is embedded once").containsOnlyOnce("refund the invoice",
                "A refund reverses the invoice.");
    }

    @Test
    void embedsACandidateStoredWithoutAVectorOrWithOneOfAnotherSize() {
        Rows propositions = new Rows(new Counts());
        Proposition bare = proposition("billing", "A refund reverses the invoice.", 0.8, List.of("a"), List.of());
        Proposition resized = proposition("billing", "Refund the invoice now.", 0.8, List.of("b"), List.of());
        propositions.rows.put(bare.getId(), new Row(bare.getContextIdValue(), PropositionCodec.write(bare), null));
        propositions.rows.put(resized.getId(), new Row(resized.getContextIdValue(), PropositionCodec.write(resized),
                PropositionCodec.vector(new float[] { 1f, 2f })));

        assertThat(propositions.findSimilarWithScores(TextSimilaritySearchRequest.create("refund invoice", 0.5, 5)))
                .extracting(SimilarityResult::getMatch).containsExactlyInAnyOrder(bare, resized);
    }

    @Test
    void searchesNothingByMeaningWithoutAnEmbeddingModel() {
        Rows propositions = new Rows(null);
        Proposition refunds = propositions.save(proposition("billing", "A refund reverses the invoice.", 0.8,
                List.of("a"), List.of()));

        assertThat(propositions.getSupportsVector()).isFalse();
        assertThat(propositions.findSimilarWithScores(TextSimilaritySearchRequest.create("refund", 0.0, 5)))
                .isEmpty();
        assertThat(propositions.rows.get(refunds.getId()).vector()).isNull();
        assertThat(new Rows(new Counts()).findSimilarWithScores(TextSimilaritySearchRequest.create("refund", 0, 5)))
                .as("no candidates")
                .isEmpty();
    }

    @Test
    void aBackendFailureNamesWhatWasReadOrWrittenButNotItsText() {
        Rows broken = new Rows(null);
        broken.failure = new IllegalStateException("connection reset");
        Proposition secret = proposition("billing", "The card number is 4111.", 0.5, List.of("a"), List.of());

        assertThatThrownBy(() -> broken.save(secret)).isInstanceOf(IllegalStateException.class)
                .hasMessage("Proposition '" + secret.getId() + "' in context 'billing' could not be written "
                        + "(IllegalStateException)")
                .hasMessageNotContaining("4111")
                .hasCause(broken.failure);
        assertThatThrownBy(() -> broken.findById("p1")).hasMessageStartingWith("Proposition 'p1' could not be read");
        assertThatThrownBy(broken::findAll).hasMessageStartingWith("The propositions could not be read");
        assertThatThrownBy(() -> broken.findByContextIdValue("billing"))
                .hasMessageStartingWith("The propositions of context 'billing' could not be read");
        assertThatThrownBy(() -> broken.delete("p1")).hasMessageStartingWith("Proposition 'p1' could not be deleted");
        assertThatThrownBy(broken::count).hasMessageStartingWith("The propositions could not be counted");

        broken.failure = new IllegalArgumentException("bad id");
        assertThatThrownBy(() -> broken.findById("p1")).isSameAs(broken.failure);
    }

    @Test
    void aZeroVectorIsSimilarToNothing() {
        assertThat(StoredPropositionRepository.cosine(new float[] { 0f, 0f }, new float[] { 1f, 1f })).isZero();
        assertThat(StoredPropositionRepository.cosine(new float[] { 1f, 0f }, new float[] { 1f, 0f })).isEqualTo(1.0);
    }

    @Test
    void theCodecReadsBackWhatItWrote() {
        Proposition proposition = proposition("billing", "Invoices carry tax.", 0.8, List.of("work-1"),
                List.of(new EntityMention("work-1", "Requirements", "readiness:work-1", MentionRole.SUBJECT,
                        Map.of("source", "verdict"))));
        float[] embedding = { 0.1f, -2.5f, 3f };

        assertThat(PropositionCodec.read(PropositionCodec.write(proposition))).isEqualTo(proposition);
        assertThat(PropositionCodec.vector(PropositionCodec.vector(embedding))).containsExactly(embedding);
        assertThat(PropositionCodec.vector((float[]) null)).isNull();
        assertThat(PropositionCodec.vector((String) null)).isNull();
        assertThat(PropositionCodec.vector("")).isNull();
    }

    private static Proposition proposition(String context, String text, double importance, List<String> grounding,
            List<EntityMention> mentions) {
        return Proposition.create(UUID.randomUUID().toString(), context, text, mentions, 0.9, 0.0, importance, "test",
                grounding, NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(),
                NOW, NOW, false);
    }

    private record Row(String context, String document, String vector) {
    }

    /** The repository over a map, as a backend would hold its documents and vectors. */
    private static final class Rows extends StoredPropositionRepository {

        final Map<String, Row> rows = new LinkedHashMap<>();

        RuntimeException failure;

        Rows(EmbeddingService embeddings) {
            super(embeddings);
        }

        @Override
        protected void put(Proposition proposition, float[] embedding) {
            fail();
            this.rows.put(proposition.getId(), new Row(proposition.getContextIdValue(),
                    PropositionCodec.write(proposition), PropositionCodec.vector(embedding)));
        }

        @Override
        protected Optional<Stored> get(String id) {
            fail();
            return Optional.ofNullable(this.rows.get(id)).map(Rows::stored);
        }

        @Override
        protected List<Stored> all() {
            fail();
            return this.rows.values().stream().map(Rows::stored).toList();
        }

        @Override
        protected List<Stored> inContext(String context) {
            fail();
            return this.rows.values().stream().filter(row -> row.context().equals(context)).map(Rows::stored).toList();
        }

        @Override
        protected boolean remove(String id) {
            fail();
            return this.rows.remove(id) != null;
        }

        @Override
        protected int size() {
            fail();
            return this.rows.size();
        }

        private void fail() {
            if (this.failure != null) {
                throw this.failure;
            }
        }

        private static Stored stored(Row row) {
            return new Stored(PropositionCodec.read(row.document()), PropositionCodec.vector(row.vector()));
        }
    }

    /** Counts a few words, and remembers every text it embedded. */
    private static final class Counts implements EmbeddingService {

        private static final List<String> WORDS = List.of("invoice", "refund", "password", "login");

        final List<String> embedded = new ArrayList<>();

        @Override
        public float[] embed(String text) {
            this.embedded.add(text);
            String lower = text.toLowerCase(Locale.ROOT);
            float[] vector = new float[WORDS.size() + 1];
            vector[0] = 0.1f;
            for (int i = 0; i < WORDS.size(); i++) {
                vector[i + 1] = lower.contains(WORDS.get(i)) ? 1 : 0;
            }
            return vector;
        }

        @Override
        public List<float[]> embed(List<String> texts) {
            return texts.stream().map(this::embed).toList();
        }

        @Override
        public int getDimensions() {
            return WORDS.size() + 1;
        }

        @Override
        public String getName() {
            return "word-counts";
        }

        @Override
        public String getProvider() {
            return "test";
        }

        @Override
        public PricingModel getPricingModel() {
            return PricingModel.getALL_YOU_CAN_EAT();
        }
    }
}
