package com.davidparry.factory.adapter.azure;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CosmosAccountTest {

    private static final String KEY = "S0VZX1RIQVRfTVVTVF9OT1RfTEVBSw==";

    @Test
    void theAccountIsReadFromTheEnvironment() {
        CosmosAccount account = CosmosAccount.fromEnvironment(
                Map.of(CosmosAccount.ENDPOINT, "https://factory.documents.azure.com:443/", CosmosAccount.KEY, KEY));

        assertThat(account.endpoint()).isEqualTo("https://factory.documents.azure.com:443/");
        assertThat(account.key()).isEqualTo(KEY);
    }

    @Test
    void aMissingVariableIsNamedAndNothingElseIsGuessed() {
        assertThatIllegalStateException()
                .isThrownBy(() -> CosmosAccount.fromEnvironment(Map.of(CosmosAccount.KEY, KEY)))
                .withMessageContaining(CosmosAccount.ENDPOINT)
                .withMessageContaining(CosmosAccount.KEY)
                .withMessageNotContaining(KEY);
        assertThatIllegalStateException()
                .isThrownBy(() -> CosmosAccount.fromEnvironment(Map.of(CosmosAccount.ENDPOINT, "https://x", "KEY", " ")));
        assertThatIllegalStateException().isThrownBy(() -> CosmosAccount.fromEnvironment(
                Map.of(CosmosAccount.ENDPOINT, " ", CosmosAccount.KEY, KEY)));
        assertThatIllegalStateException().isThrownBy(() -> CosmosAccount.fromEnvironment(
                Map.of(CosmosAccount.ENDPOINT, "https://x", CosmosAccount.KEY, " ")));
    }

    @Test
    void anAccountNeedsBothParts() {
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmosAccount(null, KEY)).withMessageContaining("endpoint");
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmosAccount(" ", KEY)).withMessageContaining("endpoint");
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmosAccount("https://x", null)).withMessageContaining("key");
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmosAccount("https://x", "")).withMessageContaining("key");
    }

    @Test
    void theKeyStaysOutOfItsDescription() {
        CosmosAccount account = new CosmosAccount("https://factory.documents.azure.com:443/", KEY);

        assertThat(account.toString()).contains("https://factory.documents.azure.com:443/").doesNotContain(KEY);
    }
}
