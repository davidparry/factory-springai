package com.davidparry.factory.adapter.redis;

import org.junit.jupiter.api.Test;

import io.lettuce.core.cluster.SlotHash;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RedisKeysTest {

    private final RedisKeys keys = new RedisKeys("factory");

    @Test
    void theKeysOfOneIdShareAClusterSlotSoOneScriptCanTouchThemAll() {
        String head = this.keys.tagged("board", "REQ-1", "head");
        String entries = this.keys.tagged("board", "REQ-1", "entries");

        assertThat(head).isEqualTo("factory:board:{REQ-1}:head");
        assertThat(SlotHash.getSlot(entries)).isEqualTo(SlotHash.getSlot(head));
    }

    @Test
    void anIdWithBracesStillKeepsItsKeysInOneSlot() {
        String head = this.keys.tagged("board", "a}b{c", "head");
        String hidden = this.keys.tagged("board", "a}b{c", "hidden");

        assertThat(SlotHash.getSlot(hidden)).isEqualTo(SlotHash.getSlot(head));
    }

    @Test
    void sharedKeysCarryNoTag() {
        assertThat(this.keys.shared("propositions", "ids")).isEqualTo("factory:propositions:ids");
    }

    @Test
    void aPrefixNeedsTextAndNoBraces() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RedisKeys(" "));
        assertThatIllegalArgumentException().isThrownBy(() -> new RedisKeys("app{1}"))
                .withMessageContaining("no braces");
        assertThatIllegalArgumentException().isThrownBy(() -> new RedisKeys("app}1"))
                .withMessageContaining("no braces");
    }
}
