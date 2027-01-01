package com.davidparry.factory.domain.assurance;

import java.util.List;

/**
 * Everything the shared judge reads about one output. Each part is cut to a fixed length, so a
 * judgment's cost is bounded.
 *
 * @param agent the agent whose output is judged
 * @param requirements the run's requirements
 * @param task what the agent was asked
 * @param upstream what earlier steps produced
 * @param tools the tool calls the attempt made and what they returned
 * @param earlier what an earlier attempt was told to fix; empty on the first
 */
public record JudgeBrief(String agent, Rubric rubric, String requirements, String task, String upstream,
        List<String> tools, String earlier, String output) {

    /** The most characters of any one part. */
    public static final int PART = 6000;

    public JudgeBrief {
        requirements = cap(requirements);
        task = cap(task);
        upstream = cap(upstream);
        tools = Texts.of(tools);
        earlier = cap(earlier);
        output = cap(output);
    }

    static String cap(String text) {
        String whole = Texts.of(text);
        return whole.length() <= PART ? whole : whole.substring(0, PART) + " [cut]";
    }

    public String render() {
        StringBuilder text = new StringBuilder("Judge the output of the agent ").append(this.agent)
                .append(".\nAcceptance needs a mean score of ").append(this.rubric.threshold()).append(".\n");
        part(text, "Criteria to score", String.join("\n", this.rubric.criteria()));
        part(text, "Requirements", this.requirements);
        part(text, "Task", this.task);
        part(text, "Earlier steps", this.upstream);
        part(text, "Tool calls and results", cap(String.join("\n", this.tools)));
        part(text, "What the previous attempt was told to fix", this.earlier);
        part(text, "Output to judge", this.output);
        return text.toString();
    }

    private static void part(StringBuilder text, String title, String body) {
        if (!body.isEmpty()) {
            text.append("\n## ").append(title).append('\n').append(body).append('\n');
        }
    }
}
