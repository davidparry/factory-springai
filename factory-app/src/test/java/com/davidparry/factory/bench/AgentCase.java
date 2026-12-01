package com.davidparry.factory.bench;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.NullNode;

import com.davidparry.factory.domain.longterm.KnowledgeType;

/**
 * One synthetic case of one agent, read from {@code cases/<id>.json} or made from such a case by a
 * {@link CaseVariants} rule: the input, what the board and long-term memory hold before the agent
 * runs, what the synthetic MCP server answers, what the run must show, and the scripted replies that
 * stand in for a model offline.
 *
 * @param label the kind of case, which floors and reports group by
 * @param targets the targets this case covers; a variant covers none
 * @param live whether live suites run it; a case whose script is a reply no model should give is offline only
 * @param input the agent's input as JSON, read into its input type when the case is run
 * @param mcp per synthetic MCP tool, the answer to each argument it is asked about
 * @param script for a workflow agent a list of turns, each a reply or a tool call; for an
 *        improvement agent the replies of each agent the pass reaches; a missing node when the case has none
 * @param source where the case came from, for messages
 * @param variant the rule that made it, or {@code null} for a case read from a file
 */
public record AgentCase(String id, String label, List<String> targets, boolean live, JsonNode input,
        List<BoardSeed> board, List<LongTermSeed> longTerm, Map<String, Map<String, String>> mcp, Expect expect,
        JsonNode script, String source, String variant) {

    public AgentCase {
        targets = List.copyOf(targets);
        board = List.copyOf(board);
        longTerm = List.copyOf(longTerm);
        mcp = Collections.unmodifiableMap(new LinkedHashMap<>(mcp));
        script = script == null ? NullNode.getInstance() : script;
    }

    /** The case this one was made from: its own id for a case read from a file. */
    public String anchor() {
        int cut = this.id.indexOf('~');
        return cut < 0 ? this.id : this.id.substring(0, cut);
    }

    public boolean hasScript() {
        return !this.script.isNull() && !this.script.isMissingNode();
    }

    AgentCase variant(String rule, String label, JsonNode input, List<BoardSeed> board, List<LongTermSeed> longTerm,
            Map<String, Map<String, String>> mcp, Expect expect, JsonNode script) {
        return new AgentCase(this.id + "~" + rule, label == null ? this.label : label, List.of(), this.live, input,
                board, longTerm, mcp, expect, script, this.source + " with " + rule, rule);
    }

    /**
     * An entry the board holds before the agent runs: a slice entry by {@code producer}, or, with
     * {@code attempt}, a succeeded step attempt of that agent; {@code type} is the codec's name of
     * the value's type.
     */
    public record BoardSeed(String slice, String producer, String type, JsonNode value, String attempt) {
    }

    /** A proposition in the case's long-term memory context. */
    public record LongTermSeed(KnowledgeType type, String subject, String text, double confidence, double importance,
            boolean pinned) {
    }

    /**
     * What a run must show. Output pointers are JSON pointers into the agent's output; {@code failure}
     * names the reason code the step must fail with, and no other failure may happen without one.
     *
     * @param tools the agent's tools that must run, by the names the model calls them
     * @param noTools tools that must not run
     * @param mcpCalled synthetic MCP tools that must be called
     * @param noMcp synthetic MCP tools that must not be called
     * @param promptContains text the first prompt must hold
     * @param checks named {@link BenchCheck}s the output must pass
     */
    public record Expect(Map<String, Matcher> output, String failure, List<String> tools, List<String> noTools,
            List<String> mcpCalled, List<String> noMcp, List<String> promptContains, List<String> checks) {

        public Expect {
            output = Collections.unmodifiableMap(new LinkedHashMap<>(output));
            tools = List.copyOf(tools);
            noTools = List.copyOf(noTools);
            mcpCalled = List.copyOf(mcpCalled);
            noMcp = List.copyOf(noMcp);
            promptContains = List.copyOf(promptContains);
            checks = List.copyOf(checks);
        }

        Expect withOutput(Map<String, Matcher> replaced) {
            return new Expect(replaced, this.failure, this.tools, this.noTools, this.mcpCalled, this.noMcp,
                    this.promptContains, this.checks);
        }

        Expect withoutMcp() {
            return new Expect(this.output, this.failure, this.tools, this.noTools, List.of(), List.of(),
                    this.promptContains, this.checks);
        }
    }

    /**
     * What the value at one output pointer must be. Every field set must hold: {@code is} equals it,
     * {@code contains} and {@code excludes} hold or leave out array elements, {@code mentions} are
     * found in its text ignoring case and {@code notMentions} are not, {@code size}, {@code minSize}
     * and {@code maxSize} bound an array, {@code absent} says it must be missing or null, and
     * {@code oneOf} lists the values it may take.
     */
    public record Matcher(JsonNode is, List<JsonNode> contains, List<JsonNode> excludes, List<String> mentions,
            List<String> notMentions, Integer size, Integer minSize, Integer maxSize, Boolean absent,
            List<JsonNode> oneOf) {

        public Matcher {
            contains = contains == null ? List.of() : List.copyOf(contains);
            excludes = excludes == null ? List.of() : List.copyOf(excludes);
            mentions = mentions == null ? List.of() : List.copyOf(mentions);
            notMentions = notMentions == null ? List.of() : List.copyOf(notMentions);
            oneOf = oneOf == null ? List.of() : List.copyOf(oneOf);
        }

        static Matcher is(JsonNode value) {
            return new Matcher(value, null, null, null, null, null, null, null, null, null);
        }
    }
}
