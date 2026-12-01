package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import org.springframework.ai.chat.client.ChatClient;

import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.ContextPlanner;
import com.davidparry.factory.domain.model.ContextBudget;

/**
 * One model an agent can run on, with what a call on it needs: a client built for it, the budget
 * measured against its window, its estimator, and a planner that fits memory into that budget.
 * {@code model} is {@code null} only for agents built by hand in tests.
 */
public record ModelCandidate(ResolvedModel model, ChatClient client, ContextBudget budget,
        CalibratedTokenEstimator estimator, ContextPlanner planner) {

    public ModelCandidate {
        Objects.requireNonNull(client, "client");
        Objects.requireNonNull(budget, "budget");
        Objects.requireNonNull(estimator, "estimator");
        Objects.requireNonNull(planner, "planner");
    }

    String modelName() {
        return this.model == null ? "unprofiled" : this.model.model();
    }
}
