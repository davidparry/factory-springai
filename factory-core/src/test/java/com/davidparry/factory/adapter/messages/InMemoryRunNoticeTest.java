package com.davidparry.factory.adapter.messages;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.StatusNotice;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRunNoticeTest {

    @Test
    void publishKeepsTheNotice() {
        InMemoryRunNotice notice = new InMemoryRunNotice();
        StatusNotice waiting = new StatusNotice(new WorkId("REQ-1"), RunStatus.WAITING, "clarification");
        StatusNotice completed = new StatusNotice(new WorkId("REQ-1"), RunStatus.COMPLETED, null);
        notice.publish(waiting);
        notice.publish(completed);

        assertThat(notice.published()).containsExactly(waiting, completed);
        assertThat(completed.reason()).isEmpty();
    }
}
