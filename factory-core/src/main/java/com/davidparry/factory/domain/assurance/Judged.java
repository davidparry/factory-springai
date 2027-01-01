package com.davidparry.factory.domain.assurance;

/**
 * One assessment as a run records it.
 *
 * @param step the step whose output was judged
 * @param judge the agent that judged it
 * @param tokens what the judgment cost
 */
public record Judged(String step, String agent, String judge, int score, boolean accepted, long tokens,
        Assessment assessment) {

    public static Judged of(String step, String agent, String judge, long tokens, Assessment assessment) {
        return new Judged(step, agent, judge, assessment.overall(), assessment.accepted(), tokens, assessment);
    }
}
