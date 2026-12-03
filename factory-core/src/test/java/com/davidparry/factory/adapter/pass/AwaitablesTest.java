package com.davidparry.factory.adapter.pass;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.hitl.ResponseImpact;

import com.davidparry.factory.domain.run.HumanDecision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** What a run waits on, as Embabel holds it: a request is the same request once restored, and its answer names it. */
class AwaitablesTest {

    private static final Instant AT = Instant.parse("2026-12-01T09:00:00Z");

    @Test
    void aRestoredRequestIsTheRequestTheRunSaved() {
        PersonRequest saved = new PersonRequest("HR-1", "awaitable-1", AT);

        assertThat(new PersonRequest("HR-1", "awaitable-1", AT.plusSeconds(5))).isEqualTo(saved)
                .hasSameHashCodeAs(saved);
        assertThat(new PersonRequest("HR-1")).isNotEqualTo(saved);
        assertThat(saved).isNotEqualTo("HR-1").hasToString("PersonRequest[request=HR-1]");

        QuestionsRequest asked = new QuestionsRequest(2, List.of("Which carrier?"), "awaitable-2", AT);

        assertThat(new QuestionsRequest(2, null, "awaitable-2", null)).isEqualTo(asked).hasSameHashCodeAs(asked);
        assertThat(new QuestionsRequest(2, List.of("Which carrier?"))).isNotEqualTo(asked);
        assertThat(asked).isNotEqualTo("awaitable-2").hasToString("QuestionsRequest[round=2]");
    }

    @Test
    void anAnswerNamesTheRequestItAnswersAndIsKept() {
        PersonRequest request = new PersonRequest("HR-1");
        PersonRequest.Answer answer = PersonRequest.Answer.of(request, decision("approve"));

        assertThat(answer.getAwaitableId()).isEqualTo(request.getId());
        assertThat(answer.getId()).isNotBlank().isNotEqualTo(request.getId());
        assertThat(answer.getTimestamp()).isNotNull();
        assertThat(answer.persistent()).isTrue();

        QuestionsRequest questions = new QuestionsRequest(1, List.of("Which carrier?"));
        QuestionsRequest.Answered answered = new QuestionsRequest.Answered("answer-1", questions.getId(), AT,
                "Ana's carrier is DHL.");

        assertThat(answered.getId()).isEqualTo("answer-1");
        assertThat(answered.getAwaitableId()).isEqualTo(questions.getId());
        assertThat(answered.getTimestamp()).isEqualTo(AT);
        assertThat(answered.persistent()).isTrue();
        assertThat(answered).as("the answer is a person's free text").hasToString(
                "Answered[awaitableId=" + questions.getId() + "]");
    }

    @Test
    void anAnswerToARequestTheRunNoLongerWaitsOnChangesNothing() {
        PersonRequest request = new PersonRequest("HR-1");
        AgentProcess process = mock(AgentProcess.class);
        when(process.objectsOfType(Stage.AwaitingPerson.class)).thenReturn(List.of(
                new Stage.AwaitingPerson("HR-2", new Stage.Judging(1), new Stage.Judging(1))));

        assertThat(request.onResponse(PersonRequest.Answer.of(request, decision("approve")), process))
                .isEqualTo(ResponseImpact.UNCHANGED);
        verify(process, never()).hide(any());
        verify(process, never()).addObject(any());
    }

    @Test
    void anApprovalEmbabelDeliversGoesOnTheBlackboardAndSendsTheRunOn() {
        PersonRequest request = new PersonRequest("HR-1");
        Stage.Designing approved = new Stage.Designing("design.risks", null);
        Stage.AwaitingPerson waiting = new Stage.AwaitingPerson("HR-1", new Stage.Designing("design.components", null),
                approved);
        AgentProcess process = mock(AgentProcess.class);
        when(process.objectsOfType(Stage.AwaitingPerson.class)).thenReturn(List.of(waiting));
        when(process.objectsOfType(Stage.class)).thenReturn(List.of(waiting));
        when(process.objectsOfType(HumanDecision.class)).thenReturn(List.of());
        HumanDecision decision = decision("approve");

        assertThat(request.onResponse(PersonRequest.Answer.of(request, decision), process))
                .isEqualTo(ResponseImpact.UPDATED);
        verify(process).hide(request);
        verify(process).hide(waiting);
        verify(process).addObject(decision);
        verify(process).addObject(argThat(next -> next instanceof Stage.Screening screening
                && screening.then() instanceof Stage.Designing then && then.agent().equals("design.risks")
                && !then.equals(approved)));
    }

    private static HumanDecision decision(String outcome) {
        return new HumanDecision("HR-1", "design.components#1", outcome, null, null, AT.toEpochMilli(), "k1", null);
    }
}
