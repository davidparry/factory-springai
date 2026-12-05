package com.davidparry.factory.adapter.messages;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.StatusNotice;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class NoticeCodecTest {

    private final NoticeCodec codec = new NoticeCodec(JsonFixtures.MAPPER);

    @Test
    void aNoticeSurvivesTheRoundTrip() {
        StatusNotice notice = new StatusNotice(new WorkId("REQ-1"), RunStatus.WAITING, "awaiting-answers");

        assertThat(this.codec.decode(this.codec.encode(notice))).isEqualTo(notice);
    }

    @Test
    void aNoticeWithoutARequestHasNoRequestKeySoOlderReadersSeeTheSamePayload() {
        StatusNotice notice = new StatusNotice(new WorkId("REQ-1"), RunStatus.COMPLETED, "completed");

        assertThat(this.codec.encode(notice)).isEqualTo("{\"work\":{\"value\":\"REQ-1\"},\"status\":\"COMPLETED\","
                + "\"reason\":\"completed\"}");
    }

    @Test
    void aRunWaitingForAPersonCarriesItsRequest() {
        StatusNotice notice = new StatusNotice(new WorkId("REQ-1"), RunStatus.WAITING, "awaiting-approval",
                new StatusNotice.Request("request-1", "review", "design.components#1", 1_000, ""));

        String body = this.codec.encode(notice);

        assertThat(body).contains("\"request\":{\"id\":\"request-1\"").contains("\"expiresAtMillis\":1000");
        assertThat(this.codec.decode(body)).isEqualTo(notice);
    }

    @Test
    void aRunWaitingForAnswersCarriesItsQuestions() {
        StatusNotice notice = new StatusNotice(new WorkId("REQ-1"), RunStatus.WAITING, "awaiting-answers", null,
                List.of("retention period", "who may delete records"));

        String body = this.codec.encode(notice);

        assertThat(body).isEqualTo("{\"work\":{\"value\":\"REQ-1\"},\"status\":\"WAITING\","
                + "\"reason\":\"awaiting-answers\",\"questions\":[\"retention period\",\"who may delete records\"]}");
        assertThat(this.codec.decode(body)).isEqualTo(notice);
    }

    @Test
    void aNoticeWrittenBeforeQuestionsReadsAsAskingNone() {
        StatusNotice notice = this.codec.decode("{\"work\":{\"value\":\"REQ-1\"},\"status\":\"WAITING\","
                + "\"reason\":\"awaiting-answers\"}");

        assertThat(notice.questions()).isEmpty();
        assertThat(notice).isEqualTo(new StatusNotice(new WorkId("REQ-1"), RunStatus.WAITING, "awaiting-answers"));
    }

    @Test
    void aBodyThatIsNotANoticeIsRefused() {
        assertThatIllegalStateException().isThrownBy(() -> this.codec.decode("{not json"))
                .withMessage("Could not read a status notice");
    }
}
