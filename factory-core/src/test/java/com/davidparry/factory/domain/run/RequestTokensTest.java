package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequestTokensTest {

    @Test
    void anIssuedLinksStringLeavesOutItsToken() {
        RequestTokens.Issued issued = new RequestTokens.Issued("request-1", "token-1", "hash-1");

        assertThat(issued).hasToString("Issued[request=request-1]");
    }
}
