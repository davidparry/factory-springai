package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.CatalogDraft.Criterion;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogDraftTest {

    @Test
    void aDraftWithoutCriteriaHasNoLines() {
        assertThat(new CatalogDraft(null).criteria()).isEmpty();
        assertThat(new CatalogDraft(null).lines()).isEmpty();
        assertThat(new CatalogDraft(null).overlaps()).as("a draft from before overlaps repeats nothing").isEmpty();
        assertThat(new CatalogDraft(null, null).overlaps()).isEmpty();
    }

    @Test
    void theDraftKeepsItsOwnCopyOfTheOverlaps() {
        List<CatalogDraft.Overlap> given = new ArrayList<>(List.of(new CatalogDraft.Overlap("REQ-004",
                CatalogDraft.Kind.DUPLICATE, "Gift cards are sold.", "Gift cards", "requirements/gift-cards.json")));
        CatalogDraft draft = new CatalogDraft(List.of(), given);
        given.clear();

        assertThat(draft.overlaps()).extracting(CatalogDraft.Overlap::requirement).containsExactly("REQ-004");
        assertThat(draft.lines()).isEmpty();
        assertThat(CatalogDraft.Kind.valueOf("CONFLICT")).isEqualTo(CatalogDraft.Kind.CONFLICT);
    }

    @Test
    void theDraftKeepsItsOwnCopyOfTheCriteria() {
        List<Criterion> given = new ArrayList<>(List.of(new Criterion("AC-1", "The name is not empty.")));
        CatalogDraft draft = new CatalogDraft(given);
        given.clear();

        assertThat(draft.lines()).containsExactly("AC-1: The name is not empty.");
    }

    @Test
    void aCriterionWithoutAnIdIsNumberedWhereItSits() {
        CatalogDraft draft = new CatalogDraft(List.of(new Criterion("AC-7", "The name is not empty."),
                new Criterion(null, "The API failure is reported."), new Criterion("   ", "The joke is cached.")));

        assertThat(draft.lines()).containsExactly("AC-7: The name is not empty.",
                "AC-2: The API failure is reported.", "AC-3: The joke is cached.");
        assertThat(draft.ids()).containsExactly("AC-7", "AC-2", "AC-3");
        assertThat(draft.criteria()).extracting(Criterion::numbered).containsExactly(false, true, true);
    }

    @Test
    void aCriterionWithoutTextKeepsItsIdAndSaysNothing() {
        CatalogDraft draft = new CatalogDraft(List.of(new Criterion("AC-1", null),
                new Criterion(" AC-2 ", "  The name is not empty.  ")));

        assertThat(draft.lines()).containsExactly("AC-1: ", "AC-2: The name is not empty.");
    }
}
