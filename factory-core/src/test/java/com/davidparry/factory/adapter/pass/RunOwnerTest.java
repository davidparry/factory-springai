package com.davidparry.factory.adapter.pass;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class RunOwnerTest {

    @Test
    void anOwnerIsKnownByItsIdAndCarriesNoEmail() {
        RunOwner owner = new RunOwner("ana");

        assertThat(owner.getId()).isEqualTo("ana");
        assertThat(owner.getDisplayName()).isEqualTo("ana");
        assertThat(owner.getUsername()).isEqualTo("ana");
        assertThat(owner.getEmail()).isNull();
        assertThatNullPointerException().isThrownBy(() -> new RunOwner(null)).withMessage("id");
    }
}
