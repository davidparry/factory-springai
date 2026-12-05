package com.davidparry.factory.domain.design;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskPlanTest {

    @Test
    void whatAPlanLeavesOutIsEmpty() {
        TaskPlan.Task task = new TaskPlan.Task(null, null, null);

        assertThat(new TaskPlan(null).tasks()).isEmpty();
        assertThat(task.id()).isEmpty();
        assertThat(task.requirementId()).isEmpty();
        assertThat(task.summary()).isEmpty();
    }
}
