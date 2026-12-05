package com.davidparry.factory.domain.readiness;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.CriteriaConflicts.Conflict;

import static org.assertj.core.api.Assertions.assertThat;

class CriteriaConflictsTest {

    @Test
    void aCriterionThatSaysItIsContraryToAnotherContradictsIt() {
        String requirements = """
                REQ-9: Refunds
                AC-1: Every refund writes an audit record.
                AC-2: A refund is confirmed by email.
                AC-3: Contrary to AC-1, this must never happen: every refund writes an audit record.
                """;

        assertThat(CriteriaConflicts.first(requirements)).contains(new Conflict("AC-1", "AC-3"));
    }

    @Test
    void contraryToACriterionTheTextDoesNotHoldIsNoConflict() {
        assertThat(CriteriaConflicts.first("AC-1: Refunds are audited.\nAC-2: Contrary to AC-7, refunds are fast."))
                .isEmpty();
    }

    @Test
    void theSameStatementWithAndWithoutANegationContradictsItself() {
        assertThat(CriteriaConflicts.first("AC-1: A refund is allowed after delivery.\n"
                + "AC-2: A refund is not allowed after delivery.")).contains(new Conflict("AC-1", "AC-2"));
        assertThat(CriteriaConflicts.first("AC-1: Refunds are always audited.\nAC-2: Refunds are never audited."))
                .contains(new Conflict("AC-1", "AC-2"));
        assertThat(CriteriaConflicts.first("AC-1: Orders ship free of charge.\n"
                + "AC-2: Orders don't ship free of charge.")).as("the auxiliary goes with its negation")
                .contains(new Conflict("AC-1", "AC-2"));
        assertThat(CriteriaConflicts.first("AC-1: The agent can't refund a voided payment.\n"
                + "AC-2: The agent can refund a voided payment.")).contains(new Conflict("AC-1", "AC-2"));
    }

    @Test
    void twoNegationsCancelOut() {
        assertThat(CriteriaConflicts.first("AC-1: Refunds are allowed.\nAC-2: Refunds are not never allowed."))
                .isEmpty();
    }

    @Test
    void aStatementThatIsOnlyANegationContradictsNothing() {
        assertThat(CriteriaConflicts.first("AC-1: Never.\nAC-2: Always.")).isEmpty();
    }

    @Test
    void negationsOfQuantitiesThatDifferAreDifferentStatements() {
        assertThat(CriteriaConflicts.first("AC-1: A refund within 30 days is allowed.\n"
                + "AC-2: A refund within 60 days is not allowed.")).isEmpty();
    }

    @Test
    void theSameStatementWithOneQuantityChangedContradictsItself() {
        assertThat(CriteriaConflicts.first("AC-1: A card payment can be refunded within 30 days of the payment.\n"
                + "AC-2: A card payment can be refunded within 14 days of the payment."))
                .contains(new Conflict("AC-1", "AC-2"));
        assertThat(CriteriaConflicts.first("AC-1: Orders over $50 ship free.\nAC-2: Orders over $80 ship free."))
                .as("a currency sign before the number").contains(new Conflict("AC-1", "AC-2"));
        assertThat(CriteriaConflicts.first("AC-1: The fee is 2.50 euros.\nAC-2: The fee is 3 euros."))
                .contains(new Conflict("AC-1", "AC-2"));
    }

    @Test
    void oneQuantitySpeltTwoWaysIsTheSameQuantity() {
        assertThat(CriteriaConflicts.first("AC-1: Fees are 10 percent.\nAC-2: Fees are 10%.\n"
                + "AC-3: Refunds take 100.00 EUR.\nAC-4: Refunds take 100 eur.\n"
                + "AC-5: A retry waits 500 ms.\nAC-6: A retry waits 500 milliseconds.\n"
                + "AC-7: The job runs 3 retries.\nAC-8: The job runs 3 retry.\n"
                + "AC-9: The card holds 1,000 dollars.\nAC-10: The card holds 1000 USD.")).isEmpty();
    }

    @Test
    void quantitiesInDifferentUnitsAreLeftToTheJudge() {
        assertThat(CriteriaConflicts.first("AC-1: Refunds arrive within 2 days.\nAC-2: Refunds arrive within 48 hours."))
                .isEmpty();
    }

    @Test
    void criteriaThatDifferInTwoQuantitiesAreExamples() {
        String examples = IntStream.rangeClosed(3, 120)
                .mapToObj(n -> ("AC-%d: Given a settled card payment of %d.00 EUR, when the agent refunds %d.00 EUR"
                        + " of it, the payment keeps 100.00 EUR and the audit record names the agent.%n")
                        .formatted(n, 100 + n, n))
                .collect(Collectors.joining());

        assertThat(CriteriaConflicts.first(examples)).isEmpty();
    }

    @Test
    void numbersWithoutAUnitArePartOfTheStatement() {
        assertThat(CriteriaConflicts.first("AC-1: Tier 1 costs 10 EUR.\nAC-2: Tier 2 costs 10 EUR.")).isEmpty();
        assertThat(CriteriaConflicts.first("AC-1: Tier 1 costs 10 EUR.\nAC-2: Tier 1 costs 20 EUR."))
                .contains(new Conflict("AC-1", "AC-2"));
    }

    @Test
    void theSameCriterionTwiceIsNoConflict() {
        assertThat(CriteriaConflicts.first("AC-1: Refunds take 3 days.\nAC-2: Refunds take 3 days.")).isEmpty();
    }

    @Test
    void criteriaOnOneLineAreReadOneByOne() {
        assertThat(CriteriaConflicts.first("Requirement REQ-4. AC-1: refunds are audited. AC-2: refunds are not audited."))
                .contains(new Conflict("AC-1", "AC-2"));
    }

    @Test
    void aCriterionEndsWithItsParagraph() {
        String requirements = """
                AC-1: Refunds are audited.

                Support reads the audit log every week.
                AC-2: Refunds are not audited.
                """;

        assertThat(CriteriaConflicts.first(requirements)).contains(new Conflict("AC-1", "AC-2"));
    }

    @Test
    void theFirstConflictInWritingOrderIsReported() {
        assertThat(CriteriaConflicts.first("AC-1: Refunds take 3 days.\nAC-2: Exports are allowed.\n"
                + "AC-3: Exports are not allowed.\nAC-4: Refunds take 5 days.")).map(Conflict::question)
                .contains("which of AC-2 and AC-3 holds");
    }

    @Test
    void storiesTheJudgeFindsReadyHoldNoConflict() {
        String complete = """
                REQ-1: Refund a card payment

                As a support agent I want to refund a settled card payment, in full or in part, so that
                the customer gets their money back.

                Acceptance criteria
                AC-1: Given a settled card payment, when the agent refunds the full amount, the payment
                status becomes REFUNDED.
                AC-2: A partial refund larger than the amount still refundable is rejected with error
                REFUND_EXCEEDS_BALANCE, and nothing is refunded.
                AC-3: Every refund writes an audit record with the agent id, the amount and the time.

                Out of scope: refunds of bank transfers.
                """;

        assertThat(CriteriaConflicts.first(complete)).isEmpty();
        assertThat(CriteriaConflicts.first("No criteria at all.")).isEmpty();
    }
}
