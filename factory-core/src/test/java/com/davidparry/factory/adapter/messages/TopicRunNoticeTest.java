package com.davidparry.factory.adapter.messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.StatusNotice;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicRunNoticeTest {

    private final List<String> published = new ArrayList<>();

    private final NoticeCodec codec = new NoticeCodec(JsonFixtures.MAPPER);

    private final TopicRunNotice notice = new TopicRunNotice(this.published::add, this.codec);

    @Test
    void aNoticeIsPublishedAsItsWorkStatusAndReason() {
        StatusNotice waiting = new StatusNotice(new WorkId("REQ-1"), RunStatus.WAITING, "clarification");
        this.notice.publish(waiting);

        assertThat(this.published).hasSize(1);
        assertThat(this.codec.decode(this.published.getFirst())).isEqualTo(waiting);
        assertThat(JsonFixtures.MAPPER.readValue(this.published.getFirst(), Map.class))
            .containsOnlyKeys("work", "status", "reason");
    }

    @Test
    void aBodyThatIsNotANoticeCannotBeRead() {
        assertThatThrownBy(() -> this.codec.decode("not a notice")).isInstanceOf(IllegalStateException.class)
            .hasMessage("Could not read a status notice");
    }
}
