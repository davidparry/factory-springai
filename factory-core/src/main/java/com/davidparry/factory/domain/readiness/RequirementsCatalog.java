package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;

/**
 * The requirements file the next stage reads. {@code project} and {@code description} name the
 * application. {@code requirements} holds every accepted entry, at least one once a verdict is
 * READY, and as many as the text separates. Each entry is a story, its acceptance criteria, and
 * the feature file those criteria become.
 */
public record RequirementsCatalog(String project, String description, List<Requirement> requirements) {

    /** Where the next stage reads the scenarios for these requirements. */
    public static final String FEATURE_FILE = "src/test/resources/features/requirements.feature";

    private static final Pattern REQUIREMENT = Pattern.compile("(?i)^REQ-(\\d+)\\s*[:.)\\-]?\\s*(.*)$");

    private static final Pattern CRITERION = Pattern.compile("(?i)^AC-\\d+\\s*[:.)\\-]\\s*(.+)$");

    private static final Pattern GIVEN = Pattern.compile("(?i)^given\\b.+");

    private static final Pattern CRITERIA_HEADING = Pattern.compile("(?i)^acceptance criteria\\s*:?$");

    public RequirementsCatalog {
        project = project == null ? "" : project.strip();
        description = description == null ? "" : description.strip();
        requirements = requirements == null ? List.of() : List.copyOf(requirements);
    }

    /** No file yet. A merge takes the incoming project and description. */
    public static RequirementsCatalog empty() {
        return new RequirementsCatalog("", "", List.of());
    }

    /**
     * The catalog of one READY verdict: the requirements text, split into one entry per
     * {@code REQ-} heading, with that heading's acceptance criteria. A text with no heading is one
     * entry, and its criteria are the lines the verdict cited.
     *
     * @param sequence the verdict entry the catalog was drawn from
     */
    public static Optional<Accepted> accepted(BoardView board, String project) {
        List<MemoryEntry> verdicts = board.entries(MemoryId.DECISIONS, ReadinessVerdict.class).stream()
                .filter(entry -> entry.producer().kind() == Producer.Kind.AGENT)
                .toList();
        if (verdicts.isEmpty()) {
            return Optional.empty();
        }
        MemoryEntry newest = verdicts.getLast();
        ReadinessVerdict verdict = board.decode(newest, ReadinessVerdict.class);
        if (verdict.status() != ReadinessStatus.READY) {
            return Optional.empty();
        }
        String text = board.latest(MemoryId.REQUIREMENTS, String.class).orElse("");
        List<Requirement> entries = entries(text, verdict.criteriaChecklist());
        if (entries.isEmpty()) {
            return Optional.empty();
        }
        String description = paragraph(text.isBlank() ? entries.getFirst().story() : text);
        return Optional.of(new Accepted(new RequirementsCatalog(project, description, entries), newest.sequence()));
    }

    /** Adds {@code incoming} entries. An id already stored with the same title is replaced; a different title takes the next free id. */
    public RequirementsCatalog merge(RequirementsCatalog incoming) {
        LinkedHashMap<String, Requirement> byId = new LinkedHashMap<>();
        for (Requirement requirement : this.requirements) {
            byId.put(requirement.id(), requirement);
        }
        for (Requirement requirement : incoming.requirements) {
            Requirement stored = byId.get(requirement.id());
            if (stored != null && !stored.title().equals(requirement.title())) {
                requirement = requirement.withId(nextId(byId));
            }
            byId.put(requirement.id(), requirement);
        }
        return new RequirementsCatalog(this.project.isBlank() ? incoming.project : this.project,
                this.description.isBlank() ? incoming.description : this.description, List.copyOf(byId.values()));
    }

    /** The document, pretty-printed, in the shape the next stage reads. */
    public String toJson() {
        StringBuilder out = new StringBuilder();
        out.append("{\n");
        out.append("  \"project\": ").append(quote(this.project)).append(",\n");
        out.append("  \"description\": ").append(quote(this.description)).append(",\n");
        out.append("  \"requirements\": [\n");
        for (int i = 0; i < this.requirements.size(); i++) {
            Requirement requirement = this.requirements.get(i);
            out.append("    {\n");
            out.append("      \"id\": ").append(quote(requirement.id())).append(",\n");
            out.append("      \"title\": ").append(quote(requirement.title())).append(",\n");
            out.append("      \"status\": ").append(quote(requirement.status())).append(",\n");
            out.append("      \"story\": ").append(quote(requirement.story())).append(",\n");
            out.append("      \"acceptanceCriteria\": [\n");
            List<String> criteria = requirement.acceptanceCriteria();
            for (int c = 0; c < criteria.size(); c++) {
                out.append("        ").append(quote(criteria.get(c)));
                out.append(c + 1 < criteria.size() ? ",\n" : "\n");
            }
            out.append("      ],\n");
            out.append("      \"featureFile\": ").append(quote(requirement.featureFile())).append("\n");
            out.append(i + 1 < this.requirements.size() ? "    },\n" : "    }\n");
        }
        out.append("  ]\n");
        out.append("}\n");
        return out.toString();
    }

    private static List<Requirement> entries(String text, List<String> cited) {
        List<Block> blocks = blocks(text);
        List<Block> usable = blocks.stream()
                .filter(block -> !block.title.isBlank() || !block.story.isEmpty() || !block.criteria.isEmpty())
                .toList();
        if (usable.isEmpty() && cited.isEmpty()) {
            return List.of();
        }
        if (usable.isEmpty()) {
            usable = List.of(new Block(0, "", new ArrayList<>(), new ArrayList<>(cited)));
        }
        List<Requirement> entries = new ArrayList<>();
        for (Block block : usable) {
            List<String> criteria = block.criteria.isEmpty() ? citedFor(block, cited, usable.size()) : block.criteria;
            if (criteria.isEmpty()) {
                criteria = List.of(block.story.isEmpty() ? title(block) : String.join(" ", block.story));
            }
            String title = title(block);
            String story = block.story.isEmpty() ? title : String.join("\n", block.story);
            String numbered = block.number > 0 ? id(block.number) : nextId(entries);
            boolean taken = entries.stream().anyMatch(entry -> entry.id().equals(numbered));
            String id = taken ? nextId(entries) : numbered;
            entries.add(new Requirement(id, title, "pending", story, criteria, FEATURE_FILE));
        }
        return List.copyOf(entries);
    }

    private static List<String> citedFor(Block block, List<String> cited, int blocks) {
        if (blocks == 1) {
            return cited;
        }
        String text = String.join("\n", block.story);
        return cited.stream().filter(text::contains).toList();
    }

    private static List<Block> blocks(String text) {
        List<Block> blocks = new ArrayList<>();
        Block current = null;
        for (String raw : text.split("\\R", -1)) {
            String line = raw.strip();
            if (line.isEmpty() || CRITERIA_HEADING.matcher(line).matches()) {
                continue;
            }
            Matcher requirement = REQUIREMENT.matcher(line);
            if (requirement.matches()) {
                current = new Block(Integer.parseInt(requirement.group(1)), requirement.group(2).strip(),
                        new ArrayList<>(), new ArrayList<>());
                blocks.add(current);
                continue;
            }
            if (current == null) {
                current = new Block(0, "", new ArrayList<>(), new ArrayList<>());
                blocks.add(current);
            }
            Matcher criterion = CRITERION.matcher(line);
            if (criterion.matches()) {
                current.criteria.add(criterion.group(1).strip());
            }
            else if (GIVEN.matcher(line).matches()) {
                current.criteria.add(line);
            }
            else {
                current.story.add(line);
            }
        }
        boolean headed = blocks.stream().anyMatch(block -> block.number > 0);
        if (headed) {
            blocks.removeIf(block -> block.number == 0 && block.criteria.isEmpty());
        }
        return blocks;
    }

    private static String title(Block block) {
        if (!block.title.isBlank()) {
            return shorten(block.title);
        }
        if (!block.story.isEmpty()) {
            return shorten(block.story.getFirst());
        }
        return shorten(block.criteria.getFirst());
    }

    private static String shorten(String text) {
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= 120 ? flat : flat.substring(0, 117) + "...";
    }

    private static String paragraph(String text) {
        String flat = text.replaceAll("\\s+", " ").strip();
        if (flat.length() <= 500) {
            return flat;
        }
        return flat.substring(0, 497) + "...";
    }

    private static String id(int number) {
        return "REQ-%03d".formatted(number);
    }

    private static String nextId(List<Requirement> entries) {
        LinkedHashMap<String, Requirement> byId = new LinkedHashMap<>();
        entries.forEach(entry -> byId.put(entry.id(), entry));
        return nextId(byId);
    }

    private static String nextId(LinkedHashMap<String, Requirement> byId) {
        int number = 1;
        while (byId.containsKey(id(number))) {
            number++;
        }
        return id(number);
    }

    static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    }
                    else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    /** One accepted requirement in the file. {@code status} is {@code pending} until a later stage implements it. */
    public record Requirement(String id, String title, String status, String story, List<String> acceptanceCriteria,
            String featureFile) {

        public Requirement {
            id = require(id, "id");
            title = require(title, "title");
            status = require(status, "status");
            story = story == null ? "" : story;
            acceptanceCriteria = acceptanceCriteria == null || acceptanceCriteria.isEmpty()
                    ? List.of(title) : List.copyOf(acceptanceCriteria);
            featureFile = require(featureFile, "featureFile");
        }

        Requirement withId(String id) {
            return new Requirement(id, this.title, this.status, this.story, this.acceptanceCriteria, this.featureFile);
        }

        private static String require(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("A requirement needs a " + field);
            }
            return value.strip();
        }
    }

    /** A catalog and the board entry it was drawn from. */
    public record Accepted(RequirementsCatalog catalog, long sequence) {
    }

    private static final class Block {

        private final int number;

        private final String title;

        private final List<String> story;

        private final List<String> criteria;

        private Block(int number, String title, List<String> story, List<String> criteria) {
            this.number = number;
            this.title = title;
            this.story = story;
            this.criteria = criteria;
        }
    }
}
