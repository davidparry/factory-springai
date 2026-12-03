package com.davidparry.factory.adapter.pass;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RunStartTest {

    @Test
    void aStartKeepsACopyOfItsContexts() {
        List<String> contexts = new ArrayList<>(List.of("billing"));
        RunStart start = new RunStart(1_000L, contexts);
        contexts.add("shipping");

        assertThat(start.contexts()).containsExactly("billing");
        assertThat(new RunStart(0L, null).contexts()).isEmpty();
    }

    @Test
    void aRunStartsAtATime() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RunStart(-1L, List.of()))
                .withMessage("A run starts at a time");
    }
}
