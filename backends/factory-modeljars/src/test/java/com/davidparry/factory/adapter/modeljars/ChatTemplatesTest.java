package com.davidparry.factory.adapter.modeljars;

import org.junit.jupiter.api.Test;

import static com.integrallis.models.runtime.chat.ChatTemplate.CHATML;
import static com.integrallis.models.runtime.chat.ChatTemplate.CHATML_NO_THINK;
import static com.integrallis.models.runtime.chat.ChatTemplate.LLAMA3;
import static com.integrallis.models.runtime.chat.ChatTemplate.SMOLLM3_NO_THINK;
import static org.assertj.core.api.Assertions.assertThat;

class ChatTemplatesTest {

    @Test
    void thinkPicksTheFormWithOrWithoutTheThinkingBlock() {
        assertThat(ChatTemplates.forThink(CHATML_NO_THINK, true)).contains(CHATML);
        assertThat(ChatTemplates.forThink(CHATML, false)).contains(CHATML_NO_THINK);
        assertThat(ChatTemplates.forThink(CHATML, true)).contains(CHATML);
        assertThat(ChatTemplates.forThink(CHATML_NO_THINK, false)).contains(CHATML_NO_THINK);
        assertThat(ChatTemplates.forThink(CHATML_NO_THINK, null)).as("unset keeps the qualified template")
            .contains(CHATML_NO_THINK);
    }

    @Test
    void aTemplateWithOneFormCannotSwitch() {
        assertThat(ChatTemplates.switchable(CHATML)).isTrue();
        assertThat(ChatTemplates.switchable(CHATML_NO_THINK)).isTrue();
        assertThat(ChatTemplates.switchable(LLAMA3)).isFalse();
        assertThat(ChatTemplates.switchable(SMOLLM3_NO_THINK)).isFalse();
        assertThat(ChatTemplates.forThink(LLAMA3, true)).isEmpty();
        assertThat(ChatTemplates.forThink(LLAMA3, false)).isEmpty();
        assertThat(ChatTemplates.forThink(SMOLLM3_NO_THINK, true)).isEmpty();
        assertThat(ChatTemplates.forThink(SMOLLM3_NO_THINK, false)).as("think switches, it never pins one form")
            .isEmpty();
        assertThat(ChatTemplates.forThink(LLAMA3, null)).contains(LLAMA3);
    }

    @Test
    void onlyAFormWithoutThinkingAnswersStraightAway() {
        assertThat(ChatTemplates.mayThink(CHATML)).isTrue();
        assertThat(ChatTemplates.mayThink(LLAMA3)).isTrue();
        assertThat(ChatTemplates.mayThink(CHATML_NO_THINK)).isFalse();
    }
}
