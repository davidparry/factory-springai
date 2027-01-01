package com.davidparry.factory.domain.assurance;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.testing.ArchitectureReview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssessmentHoldTest {

    private static final Assessment HIGH = new Assessment(List.of(new Assessment.Score("fits", 90, "seen")), 70, 0.9,
            List.of(), List.of());

    private static final Assessment LOW = new Assessment(List.of(new Assessment.Score("fits", 40, "seen")), 70, 0.9,
            List.of("thin"), List.of());

    @Test
    void anApprovalMustMatchItsScores() {
        HIGH.requireConsistent(true);
        LOW.requireConsistent(false);
        assertThatThrownBy(() -> LOW.requireConsistent(true)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("approves");
        assertThat(HIGH.heldTo(80).threshold()).isEqualTo(80);
    }

    @Test
    void reviewsHoldTheirScoresToTheThreshold() {
        DesignReview design = new DesignReview(DesignReview.APPROVED, List.of(), false, HIGH);
        assertThat(design.heldTo(70).assessment().threshold()).isEqualTo(70);
        assertThatThrownBy(() -> new DesignReview(DesignReview.APPROVED, List.of(), false, LOW).heldTo(70))
                .isInstanceOf(IllegalArgumentException.class);

        ArchitectureReview tests = new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false, "", HIGH);
        assertThat(tests.heldTo(70).assessment().threshold()).isEqualTo(70);
        assertThatThrownBy(() -> new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false, "", LOW)
                .heldTo(70)).isInstanceOf(IllegalArgumentException.class);

        DeliveryReview delivery = new DeliveryReview(true, List.of(), LOW);
        assertThat(delivery.heldTo(70).approved()).isFalse();
        assertThat(new DeliveryReview(true, List.of(), HIGH).heldTo(70).approved()).isTrue();
        assertThat(new DeliveryReview(false, List.of(), HIGH).heldTo(70).approved()).isFalse();
    }
}
