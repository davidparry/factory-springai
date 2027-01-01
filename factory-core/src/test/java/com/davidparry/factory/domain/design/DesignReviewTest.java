package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class DesignReviewTest {

    private static final DesignReview.Finding COMPONENT = new DesignReview.Finding(" component ", " billing ",
            " AC-1 ", " mixed-responsibilities ", " Billing also mails receipts. ", " Give receipts a component. ");

    private static final DesignReview.Finding TASK = new DesignReview.Finding("task", "t2", "AC-2", "extra-task",
            "Nothing asks for an export.", "Drop t2.");

    @Test
    void aReviewTrimsWhatItSaysAndTellsWhetherItSendsTheComponentsBack() {
        DesignReview review = new DesignReview(" revise ", List.of(COMPONENT, TASK), false);

        assertThat(COMPONENT).isEqualTo(new DesignReview.Finding("component", "billing", "AC-1",
                "mixed-responsibilities", "Billing also mails receipts.", "Give receipts a component."));
        assertThat(review.verdict()).isEqualTo(DesignReview.REVISE);
        assertThat(review.approved()).isFalse();
        assertThat(review.components()).isTrue();
        assertThat(new DesignReview("revise", List.of(TASK), false).components()).isFalse();
        assertThat(review.marked(true)).isEqualTo(new DesignReview("revise", List.of(COMPONENT, TASK), true));
        assertThat(review.marked(true).marked(false)).isEqualTo(review);
        assertThat(new DesignReview(DesignReview.APPROVED, null, false).approved()).isTrue();
        assertThat(new DesignReview(null, null, null)).isEqualTo(new DesignReview("", List.of(), false));
        assertThat(new DesignReview.Finding(null, null, null, null, null, null))
                .isEqualTo(new DesignReview.Finding("", "", "", "", "", ""));
    }

    @Test
    void aFindingIsTheNoteTheStepThatWritesItsTargetAgainIsGiven() {
        assertThat(COMPONENT.note()).isEqualTo("mixed-responsibilities in the component billing (AC-1): Billing also"
                + " mails receipts. Change: Give receipts a component.");
        assertThat(TASK.note()).isEqualTo("extra-task in the task t2 (AC-2): Nothing asks for an export. Change: Drop t2.");
    }

    @Test
    void finalIsTheFactorysMarkAndReadsAsNotFinalWhenTheAgentLeavesItOut() {
        DesignReview left = JsonFixtures.MAPPER.readValue("{\"verdict\":\"approved\",\"findings\":[]}", DesignReview.class);
        DesignReview marked = JsonFixtures.MAPPER.readValue("{\"verdict\":\"revise\",\"findings\":[{\"target\":\"task\","
                + "\"ref\":\"t2\",\"requirementId\":\"AC-2\",\"kind\":\"extra-task\",\"problem\":\"p\",\"change\":\"c\"}],"
                + "\"final\":true}", DesignReview.class);
        JsonNode written = JsonFixtures.MAPPER.valueToTree(marked);

        assertThat(left.last()).isFalse();
        assertThat(marked.last()).isTrue();
        assertThat(marked.findings()).extracting(DesignReview.Finding::ref).containsExactly("t2");
        assertThat(written.path("final").asBoolean()).isTrue();
        assertThat(written.has("last")).isFalse();
    }

    @Test
    void theKindsFitTheirTargets() {
        assertThat(DesignReview.TARGETS).containsExactly("component", "task");
        assertThat(DesignReview.COMPONENT_KINDS).containsExactly("extra-component", "missing-component",
                "mixed-responsibilities", "duplicates-existing", "wrong-boundary", "forbidden-dependency",
                "unhandled-state", "unhandled-failure", "unmet-security");
        assertThat(DesignReview.TASK_KINDS).containsExactly("missing-task", "extra-task", "not-tied", "wrong-place");
    }
}
