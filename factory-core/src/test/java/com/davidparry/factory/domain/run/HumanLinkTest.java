package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class HumanLinkTest {

    @Test
    void aLinkNeedsAnIssueTimeAndAnIssueThatIsNotNegative() {
        assertThat(new HumanLink("request-1", "hash-1", 0, null, 0).issuedAtMillis()).isZero();
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanLink("request-1", "hash-1", -1, "", 1))
                .withMessage("A link needs an issue time");
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanLink("request-1", "hash-1", 0, "", -1))
                .withMessage("A link's issue cannot be negative");
    }

    @Test
    void aLinkNamesTheInboxItWasSentToAndNoneWhenAPersonOrNobodyHoldsIt() {
        assertThat(new HumanLink("request-1", "hash-1", 0, HumanLink.inbox("team"), 1).inboxName()).isEqualTo("team");
        assertThat(new HumanLink("request-1", "hash-1", 0, HumanLink.person("alice"), 2).inboxName()).isEmpty();
        assertThat(new HumanLink("request-1", "hash-1", 0, null, 0).holder()).isEmpty();
        assertThat(HumanLink.issuedTo("")).isEmpty();
        assertThat(HumanLink.issuedTo("team")).isEqualTo("inbox:team");
        assertThat(new LinkTarget("REQ-1", "request-1", null).holder()).isEmpty();
    }
}
