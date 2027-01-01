package com.davidparry.factory.domain.route;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;

/** The one list of a run's steps, in the order a run first reaches them, and what each needs before it. */
public final class RouteSteps {

    public static final List<AgentId> ORDER = List.of(AgentId.ARCHITECTURE_SURVEY, AgentId.SECURITY_REVIEW,
            AgentId.READINESS, AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_COMPONENTS, AgentId.ARCHITECTURE_SELECT,
            AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.ARCHITECTURE_DESIGN_REVIEW,
            AgentId.DESIGN_TECHNICAL, AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT,
            AgentId.ARCHITECTURE_REVIEW, AgentId.DEVELOPMENT_IMPLEMENT, AgentId.BUILD_CHECK,
            AgentId.DEVELOPMENT_VALIDATE, AgentId.ARCHITECTURE_DELIVERY_REVIEW);

    public static final List<String> NAMES = ORDER.stream().map(AgentId::value).toList();

    /** The step that must have succeeded before each step runs. */
    private static final Map<AgentId, AgentId> NEEDS = Map.ofEntries(
            Map.entry(AgentId.SECURITY_REVIEW, AgentId.ARCHITECTURE_SURVEY),
            Map.entry(AgentId.READINESS, AgentId.ARCHITECTURE_SURVEY),
            Map.entry(AgentId.REQUIREMENTS_CATALOG, AgentId.READINESS),
            Map.entry(AgentId.DESIGN_COMPONENTS, AgentId.REQUIREMENTS_CATALOG),
            Map.entry(AgentId.ARCHITECTURE_SELECT, AgentId.DESIGN_COMPONENTS),
            Map.entry(AgentId.DESIGN_RISKS, AgentId.DESIGN_COMPONENTS),
            Map.entry(AgentId.DESIGN_TASK_PLAN, AgentId.DESIGN_RISKS),
            Map.entry(AgentId.TRACEABILITY, AgentId.DESIGN_TASK_PLAN),
            Map.entry(AgentId.ARCHITECTURE_DESIGN_REVIEW, AgentId.TRACEABILITY),
            Map.entry(AgentId.DESIGN_TECHNICAL, AgentId.ARCHITECTURE_DESIGN_REVIEW),
            Map.entry(AgentId.TESTS_SETUP, AgentId.DESIGN_TECHNICAL),
            Map.entry(AgentId.TESTS_SCENARIOS, AgentId.TESTS_SETUP),
            Map.entry(AgentId.TESTS_UNIT, AgentId.TESTS_SCENARIOS),
            Map.entry(AgentId.ARCHITECTURE_REVIEW, AgentId.TESTS_UNIT),
            Map.entry(AgentId.DEVELOPMENT_IMPLEMENT, AgentId.ARCHITECTURE_REVIEW),
            Map.entry(AgentId.BUILD_CHECK, AgentId.DEVELOPMENT_IMPLEMENT),
            Map.entry(AgentId.DEVELOPMENT_VALIDATE, AgentId.BUILD_CHECK),
            Map.entry(AgentId.ARCHITECTURE_DELIVERY_REVIEW, AgentId.DEVELOPMENT_VALIDATE));

    /** The moves back to an earlier step, besides those into and out of the security checkpoints. */
    private static final Map<AgentId, Set<AgentId>> BACK = Map.of(
            AgentId.REQUIREMENTS_CATALOG, Set.of(AgentId.READINESS),
            AgentId.ARCHITECTURE_DESIGN_REVIEW, Set.of(AgentId.DESIGN_COMPONENTS, AgentId.DESIGN_TASK_PLAN),
            AgentId.ARCHITECTURE_REVIEW, Set.of(AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT),
            AgentId.DEVELOPMENT_IMPLEMENT, Set.of(AgentId.DESIGN_COMPONENTS, AgentId.TESTS_SCENARIOS,
                    AgentId.TESTS_UNIT),
            AgentId.BUILD_CHECK, Set.of(AgentId.DEVELOPMENT_IMPLEMENT),
            AgentId.DEVELOPMENT_VALIDATE, Set.of(AgentId.DEVELOPMENT_IMPLEMENT),
            AgentId.ARCHITECTURE_DELIVERY_REVIEW, Set.of(AgentId.DEVELOPMENT_IMPLEMENT));

    private RouteSteps() {
    }

    /** The step {@code step} needs; the survey needs nothing and names itself. */
    public static AgentId needs(AgentId step) {
        return NEEDS.getOrDefault(step, step);
    }

    /** Whether a run may go from {@code from} straight to {@code to}. */
    public static boolean allows(AgentId from, AgentId to) {
        return AgentId.SECURITY_REVIEW.equals(from) || AgentId.SECURITY_REVIEW.equals(to)
                || ORDER.indexOf(to) >= ORDER.indexOf(from) || BACK.getOrDefault(from, Set.of()).contains(to);
    }
}
