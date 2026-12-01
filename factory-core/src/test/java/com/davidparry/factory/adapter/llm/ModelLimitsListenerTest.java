package com.davidparry.factory.adapter.llm;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThatNoException;

class ModelLimitsListenerTest {

    @Test
    void withoutAListenerAMismatchIsOnlyLogged() {
        assertThatNoException()
                .isThrownBy(() -> ModelLimitsListener.none().mismatch(ModelRole.DECISION, "qwen3:4b", true));
    }
}
