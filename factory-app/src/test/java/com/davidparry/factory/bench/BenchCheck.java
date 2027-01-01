package com.davidparry.factory.bench;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.io.DefaultResourceLoader;

import tools.jackson.databind.JsonNode;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.improvement.GitHubChangePublisher;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;

/**
 * A named property a case can ask its output to have beyond its pointers: one that holds whatever
 * words the model chose, such as every acceptance criterion being on a READY checklist.
 */
public enum BenchCheck {

    /**
     * A READY verdict lists every acceptance criterion the requirements state, and a component
     * draft cites each of them in some component.
     */
    COVERS_EVERY_CRITERION("covers-every-criterion", ReadinessVerdict.class, ComponentDraft.class) {
        @Override
        Optional<String> failure(Subject subject) {
            String covered;
            String what;
            if (subject.output().has("components")) {
                StringBuilder cited = new StringBuilder();
                subject.output().path("components").forEach(component -> cited.append(component.path("requirementIds")));
                covered = cited.toString();
                what = "no component cites ";
            }
            else if ("READY".equals(subject.output().path("status").asString(""))) {
                covered = subject.output().path("criteriaChecklist").toString();
                what = "the READY checklist leaves out ";
            }
            else {
                return Optional.empty();
            }
            List<String> missing = criteria(subject.requirements()).stream()
                    .filter(id -> !Pattern.compile("\\b" + Pattern.quote(id) + "\\b").matcher(covered).find())
                    .toList();
            return missing.isEmpty() ? Optional.empty() : Optional.of(what + String.join(", ", missing));
        }
    },

    /** Every requirement id the output cites is one the requirements state. */
    CITES_ONLY_KNOWN_IDS("cites-only-known-ids", ComponentDraft.class, TaskPlan.class, TraceabilityReport.class) {
        @Override
        Optional<String> failure(Subject subject) {
            List<String> unknown = cited(subject.output()).stream()
                    .filter(id -> !subject.requirements().contains(id)).toList();
            return unknown.isEmpty() ? Optional.empty()
                    : Optional.of("cites " + String.join(", ", unknown) + ", which the requirements do not state");
        }
    },

    /** No two components, or no two tasks, share an id. */
    UNIQUE_IDS("unique-ids", ComponentDraft.class, TaskPlan.class) {
        @Override
        Optional<String> failure(Subject subject) {
            JsonNode items = subject.output().has("components") ? subject.output().path("components")
                    : subject.output().path("tasks");
            Set<String> seen = new LinkedHashSet<>();
            Set<String> repeated = new LinkedHashSet<>();
            for (JsonNode item : items) {
                String id = item.path("id").asString("");
                if (!seen.add(id)) {
                    repeated.add(id);
                }
            }
            return repeated.isEmpty() ? Optional.empty() : Optional.of("repeats the ids " + repeated);
        }
    },

    /** The chosen entries are among the candidates and fit the room together. */
    WITHIN_ROOM("within-room", ContextSelection.class) {
        @Override
        Optional<String> failure(Subject subject) {
            Map<String, Integer> tokens = new HashMap<>();
            for (JsonNode candidate : subject.input().path("candidates")) {
                tokens.put(candidate.path("id").asString(""), candidate.path("tokens").asInt());
            }
            int used = 0;
            List<String> unknown = new ArrayList<>();
            for (JsonNode id : subject.output().path("ids")) {
                Integer cost = tokens.get(id.asString(""));
                if (cost == null) {
                    unknown.add(id.asString(""));
                }
                else {
                    used += cost;
                }
            }
            int room = subject.input().path("room").asInt();
            if (!unknown.isEmpty()) {
                return Optional.of("chooses " + unknown + ", which are not candidates");
            }
            return used <= room ? Optional.empty()
                    : Optional.of("chooses " + used + " tokens of entries for a room of " + room);
        }
    },

    /** Every file the decision edits is a markdown file in the judged agent's pack. */
    EDITS_IN_PACK("edits-in-pack", Decision.class) {
        @Override
        Optional<String> failure(Subject subject) {
            String agent = subject.output().path("judgment").path("agent").asString("");
            JsonNode edits = subject.output().path("judgment").path("edits");
            if (agent.isBlank() || edits.isEmpty()) {
                return Optional.of("the decision names no agent or edits no file");
            }
            Set<String> sources = new ClasspathAgentPackLoader(new DefaultResourceLoader())
                    .packSources(new AgentId(agent)).keySet();
            for (JsonNode edit : edits) {
                String path = edit.path("path").asString("");
                if (!path.startsWith(GitHubChangePublisher.PACK_ROOT)
                        || !sources.contains(path.substring(GitHubChangePublisher.PACK_ROOT.length()))) {
                    return Optional.of(path + " is not an existing source file in " + agent + "'s pack");
                }
            }
            return Optional.empty();
        }
    };

    private static final Pattern CRITERION = Pattern.compile("\\bAC-\\d+\\b");

    private static final Pattern REQUIREMENT = Pattern.compile("\\b(?:AC|REQ)-\\d+\\b");

    private final String code;

    private final Set<Class<?>> outputs;

    BenchCheck(String code, Class<?>... outputs) {
        this.code = code;
        this.outputs = Set.of(outputs);
    }

    public String code() {
        return this.code;
    }

    /** Whether the check reads an output of {@code type}. */
    public boolean appliesTo(Class<?> type) {
        return this.outputs.contains(type);
    }

    /** Why the output fails the check, or empty when it passes. */
    abstract Optional<String> failure(Subject subject);

    public static Optional<BenchCheck> named(String code) {
        for (BenchCheck check : values()) {
            if (check.code.equals(code)) {
                return Optional.of(check);
            }
        }
        return Optional.empty();
    }

    /** The acceptance criteria ids {@code text} states, in order. */
    static List<String> criteria(String text) {
        Set<String> ids = new LinkedHashSet<>();
        Matcher found = CRITERION.matcher(text == null ? "" : text);
        while (found.find()) {
            ids.add(found.group());
        }
        return List.copyOf(ids);
    }

    private static List<String> cited(JsonNode output) {
        Set<String> ids = new LinkedHashSet<>();
        Matcher found = REQUIREMENT.matcher(output.toString());
        while (found.find()) {
            ids.add(found.group());
        }
        return List.copyOf(ids);
    }

    /** What a check reads: the case's input, the run's output, and the requirements text the input holds. */
    record Subject(JsonNode input, JsonNode output, String requirements) {
    }
}
