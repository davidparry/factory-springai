package com.davidparry.factory.domain.design;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskPlanGuardTest {

    private static final ComponentDraft REFUNDS = new ComponentDraft(List.of(
            new ComponentDraft.Component("refunds", "Refund Service", "refunds payments", List.of("AC-2", "AC-1")),
            new ComponentDraft.Component("audit", "Audit Logger", "records refunds", List.of("AC-3"))), "why");

    @Test
    void aMissingComponentDraftFails() {
        assertThat(TaskPlanGuard.problem(plan("AC-1"), null)).contains("the component draft is missing");
    }

    @Test
    void tasksThatCiteIdsOnEveryComponentPass() {
        assertThat(TaskPlanGuard.problem(plan("AC-1", "AC-3", "AC-1"), REFUNDS)).isEmpty();
    }

    @Test
    void aTaskCitingAnIdNoComponentCitesFailsNamingTheIdsItMayCite() {
        assertThat(TaskPlanGuard.problem(plan("AC-1", "REQ-1"), REFUNDS))
                .contains("t2 cites REQ-1, which no component cites; cite one of AC-1, AC-2, AC-3");
    }

    private static TaskPlan plan(String... ids) {
        List<TaskPlan.Task> tasks = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            tasks.add(new TaskPlan.Task("t" + (i + 1), ids[i], "task " + (i + 1)));
        }
        return new TaskPlan(tasks);
    }
}
