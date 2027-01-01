package com.davidparry.factory.domain.readiness;

import java.util.List;

import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

/**
 * The production writes and the verification build a run makes in its checkouts. A run with no
 * checkout applies nothing.
 */
public interface DeliverySessions {

    /** Applies a production draft in the active journal and returns the observed changes and snapshot. */
    default DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft) {
        throw new UnsupportedOperationException("no checkout applies delivery");
    }

    /** Runs the unit's full verification build, not only its unit-test task. */
    default TestRun verifyDelivery(BoardView board, ProjectFacts.Target target) {
        return TestRun.unverified(target.repository(), target.unit().id(), TestRun.BUILD,
                List.of("no spec server verifies delivery"));
    }

    /** Marks the supplied requirements implemented through their servers in the active journal. */
    default void markDelivered(BoardView board, List<SpecRequirement> requirements) {
        throw new UnsupportedOperationException("no checkout marks requirements delivered");
    }
}
