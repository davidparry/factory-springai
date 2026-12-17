package com.davidparry.factory.domain.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.TextDigest;

/**
 * The requirements catalog a checkout holds under {@code requirements/}, as it reads. The root is
 * {@code requirements/requirements.json}. It may list child files in {@code includes}, each path
 * relative to the file that declares it and kept inside {@code requirements/}. The tree reads
 * depth-first as one backlog, and an id is unique across every file. The shape is the spec tool's:
 * a project, a description, and requirements that are either an ask (the person's request, kept
 * verbatim) or a requirement derived from it. Nothing here writes the catalog. The spec server is
 * its only writer, and the factory calls it with what these methods work out: from the catalog as
 * it stands, which file a new ask goes in, what an attempt wrote, and what a person reads before
 * confirming an ask; from a step's reply, each requirement's title, story and criteria, a scenario
 * written over several lines kept as one criterion, and criteria that tell one story kept as one
 * requirement.
 */
public final class SpecDocument {

    static final String ASK = "ask_requirement";

    /** How many requirements a catalog file holds before a new ask goes in a file of its own. */
    public static final int MAX_PER_FILE = 20;

    /** The file, beside the root, the technical design's requirements go in. */
    public static final String TECHNICAL = "technical.json";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** A list mark or a criterion id in front of a line: {@code - }, {@code 2) }, {@code AC-1: }. */
    private static final Pattern MARK = Pattern.compile("^(?:[-*\\u2022]\\s*|\\d+[.)]\\s*|(?i:AC-\\d+)\\s*[:.)-]\\s*)+");

    /** A line that goes on with the scenario above it. */
    private static final Pattern STEP = Pattern.compile("(?i)^(when|then|and|but)\\b.*");

    /** A Gherkin heading, which only names the scenario under it. */
    private static final Pattern HEADING = Pattern.compile("(?i)^(scenario|scenario outline|example|feature)\\s*:.*");

    private static final Pattern GIVEN = Pattern.compile("(?i)\\bgiven\\b");

    private static final Pattern WHEN = Pattern.compile("(?i)\\bwhen\\b");

    private static final Pattern THEN = Pattern.compile("(?i)\\bthen\\b");

    /** The folder the root is in. Every file of the catalog stays inside it. */
    private final Path directory;

    /** The folder's name, which opens the path a file is shown under, such as {@code requirements}. */
    private final String folder;

    private final int maxPerFile;

    /** The root first, then each included file depth-first in listed order. */
    private final List<Part> parts = new ArrayList<>();

    /** Every requirement, in catalog order: a file's own before those of the files it includes. */
    private final List<Item> items = new ArrayList<>();

    /** Every file the tree names, in catalog order, whether or not it could be read. */
    private final List<String> files = new ArrayList<>();

    private SpecDocument(Path catalog, int maxPerFile) {
        if (maxPerFile < 1) {
            throw new IllegalArgumentException("A catalog file has to hold at least one requirement.");
        }
        this.directory = catalog.toAbsolutePath().getParent();
        this.folder = Objects.toString(this.directory.getFileName(), "");
        this.maxPerFile = maxPerFile;
    }

    /** The catalog at {@code catalog}, twenty requirements a file, or an empty one when the file is not there yet. */
    public static SpecDocument load(Path catalog) throws IOException {
        return load(catalog, MAX_PER_FILE);
    }

    /**
     * The catalog at {@code catalog} and every file it includes, or an empty one when the root is not
     * there yet. A root that is not a requirements document is refused. An include that is missing,
     * repeated, unreadable, or outside the folder is passed over, and the rest is still read: the spec
     * server's validation names it.
     */
    public static SpecDocument load(Path catalog, int maxPerFile) throws IOException {
        SpecDocument document = new SpecDocument(catalog, maxPerFile);
        String root = catalog.getFileName().toString();
        document.files.add(root);
        if (!Files.isRegularFile(catalog)) {
            document.parts.add(new Part(root));
            return document;
        }
        document.walk(root, read(catalog));
        return document;
    }

    /** Every requirement in catalog order, with the file it is in and a fingerprint of its wording. */
    public List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (Item item : this.items) {
            entries.add(new Entry(item.id, item.title, shown(item.part.path), item.isAsk(), wording(item),
                    item.criteria));
        }
        return List.copyOf(entries);
    }

    /** Every file the catalog names, relative to the folder, in catalog order, the root first. */
    public List<String> files() {
        return List.copyOf(this.files);
    }

    /**
     * An ask that holds exactly {@code request}, stripped, with nothing derived from it and no
     * confirmation: one recorded for these words that no requirement was written under. Empty when
     * there is none.
     */
    public Optional<String> emptyAsk(String request) {
        String text = request == null ? "" : request.strip();
        return this.items.stream().filter(item -> item.isAsk() && !text.isEmpty() && text.equals(item.request)
                && item.derived.isEmpty() && !item.confirmed).map(item -> item.id).findFirst();
    }

    /** The numbers of each ask's proposals still pending, by ask; an ask with none is left out. */
    public Map<String, List<Integer>> pending() {
        Map<String, List<Integer>> pending = new LinkedHashMap<>();
        for (Item item : this.items) {
            List<Integer> open = item.proposals.stream().filter(Proposal::open).map(Proposal::number).toList();
            if (!open.isEmpty()) {
                pending.put(item.id, open);
            }
        }
        return Map.copyOf(pending);
    }

    /** The ask with the highest number, which in a split catalog is not always the last one read. */
    public Optional<String> latestAsk() {
        Item latest = null;
        int highest = -1;
        for (Item item : this.items) {
            if (item.isAsk() && number(item.id) >= highest) {
                highest = number(item.id);
                latest = item;
            }
        }
        return Optional.ofNullable(latest).map(item -> item.id);
    }

    /** The requirements {@code ask} lists as derived from it; empty for an id that is not an ask. */
    public List<String> derived(String ask) {
        Item item = find(ask);
        return item == null || !item.isAsk() ? List.of() : List.copyOf(item.derived);
    }

    /** Whether {@code ask} records its decomposition confirmed, which the spec server lets only {@code by: user} set. */
    public boolean confirmed(String ask) {
        Item item = find(ask);
        return item != null && item.isAsk() && item.confirmed;
    }

    /** Whether {@code ask} records its decomposition ready, as the spec server judged it when it last decided on it. */
    public boolean ready(String ask) {
        Item item = find(ask);
        return item != null && item.isAsk() && item.ready;
    }

    /**
     * The numbers of {@code ask}'s proposals a person's approval accepts: each one the server's review
     * accepted, and each one still pending. A rejected or excluded proposal stays as it is.
     */
    public List<Integer> approvable(String ask) {
        Item item = find(ask);
        if (item == null || !item.isAsk()) {
            return List.of();
        }
        return item.proposals.stream().filter(proposal -> proposal.open() || proposal.accepted())
                .map(Proposal::number).toList();
    }

    /**
     * The file, relative to the folder, a new ask for {@code request} goes in: the root while it holds
     * fewer requirements than a file may, otherwise a file not yet in the catalog, named for the
     * request's business area. An ask and its requirements stay together even past the limit.
     */
    public Placement place(String request) {
        Part root = this.parts.getFirst();
        if (count(root) < this.maxPerFile) {
            return new Placement(root.path, true);
        }
        String base = slug(titleFrom(request == null ? "" : request));
        String name = base + ".json";
        for (int number = 2; this.files.contains(name) || Files.exists(this.directory.resolve(name)); number++) {
            name = base + "-" + number + ".json";
        }
        return new Placement(name, false);
    }

    /** Whether the catalog names {@code file}, a path relative to the folder. */
    public boolean includes(String file) {
        return this.files.contains(file);
    }

    /**
     * What a person reads to confirm {@code ask}: its request and file, then each requirement derived
     * from it with its file, who accepted its words, its story and its criteria, then each proposal
     * still pending, which approving accepts as well, and each one the server rejected, which holds
     * the ask back. Empty for an id that is not an ask.
     */
    public String outline(String ask) {
        Item item = find(ask);
        if (item == null || !item.isAsk()) {
            return "";
        }
        List<String> lines = new ArrayList<>();
        lines.add(item.id + " in " + shown(item.part.path) + ": " + item.request);
        for (String child : item.derived) {
            Item found = find(child);
            if (found == null) {
                continue;
            }
            lines.add(found.id + " " + found.title + " (" + shown(found.part.path) + ", "
                    + (found.acceptedBy.isBlank() ? "not accepted" : "accepted by " + found.acceptedBy) + ")");
            lines.add("  " + found.story);
            found.criteria.forEach(criterion -> lines.add("  - " + criterion));
        }
        for (Proposal proposal : item.proposals) {
            if (proposal.open() || proposal.rejected()) {
                lines.add("Proposal " + proposal.number() + " " + proposal.title() + " is " + proposal.status()
                        + (proposal.reason().isBlank() ? "" : ": " + proposal.reason()));
            }
        }
        return String.join("\n", lines);
    }

    /**
     * The person's request in {@code requirements}, the text the board holds: when it opens with the
     * architecture overview, only its last paragraph, the request, and nothing when that is all it
     * holds. The overview and the existing design stay out of an ask; they are how the catalog decides
     * which business behaviors belong on this project.
     */
    public static String request(String requirements) {
        String text = requirements == null ? "" : requirements.strip();
        if (!architecturePicture(text)) {
            return text;
        }
        int split = text.lastIndexOf("\n\n");
        String last = split < 0 ? "" : text.substring(split + 2).strip();
        return architecturePicture(last) ? "" : last;
    }

    /**
     * The person's request on {@code board}: the newest requirements text the catalog step did not
     * write, as {@link #request(String)} reads it. The criteria the catalog step posts after its
     * reply are not part of the request.
     */
    public static String request(BoardView board) {
        Producer catalog = Producer.agent(AgentId.REQUIREMENTS_CATALOG.value());
        List<MemoryEntry> written = board.entries(MemoryId.REQUIREMENTS, String.class).stream()
                .filter(entry -> !entry.producer().equals(catalog)).toList();
        return written.isEmpty() ? "" : request(board.decode(written.getLast(), String.class));
    }

    /**
     * Each criterion of a catalog reply as the requirement it becomes. Its story line, the one with
     * "as a" and "so that", is the story; with none, one is made from its first clause. Every other
     * line is part of a criterion: a line opened by when, then, and or but goes on with the scenario
     * above it, so a Given, When, Then written over three lines is one criterion; any other line opens
     * one. List marks and criterion ids in front of a line are dropped, and a Gherkin heading only
     * closes the scenario above it. A criterion with no text is passed over. Criteria that tell the
     * same story, whatever its case, spacing or punctuation, are one requirement under the first one's
     * story, with the scenarios of each in turn: a behavior and its edge case stay together, and the
     * spec server would not accept a second requirement with the same title.
     */
    public static List<Drafted> drafted(List<CatalogDraft.Criterion> criteria) {
        Map<String, Drafted> drafted = new LinkedHashMap<>();
        for (CatalogDraft.Criterion criterion : criteria == null ? List.<CatalogDraft.Criterion>of() : criteria) {
            String block = criterion == null || criterion.text() == null ? "" : criterion.text().strip();
            if (block.isEmpty()) {
                continue;
            }
            String story = storyOf(block);
            List<String> others = lines(block).stream().filter(line -> !line.equals(story)).toList();
            drafted.merge(told(story), new Drafted(titleOf(story), story, scenarios(others)),
                    (first, next) -> new Drafted(first.title(), first.story(), joined(first.criteria(), next.criteria())));
        }
        return List.copyOf(drafted.values());
    }

    /** A story as two criteria compare it: lowercase letters and digits, one space between words. */
    private static String told(String story) {
        return story.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    private static List<String> joined(List<String> first, List<String> next) {
        List<String> joined = new ArrayList<>(first);
        joined.addAll(next);
        return joined;
    }

    /** Whether {@code criterion} names a given, a when and a then, as the spec server requires of each. */
    public static boolean phrased(String criterion) {
        String text = criterion == null ? "" : criterion;
        return GIVEN.matcher(text).find() && WHEN.matcher(text).find() && THEN.matcher(text).find();
    }

    private static List<String> scenarios(List<String> lines) {
        List<String> scenarios = new ArrayList<>();
        StringBuilder open = null;
        for (String raw : lines) {
            String line = MARK.matcher(raw).replaceFirst("").strip();
            if (line.isEmpty()) {
                continue;
            }
            if (open != null && STEP.matcher(line).matches()) {
                while (!open.isEmpty() && ".,;:".indexOf(open.charAt(open.length() - 1)) >= 0) {
                    open.setLength(open.length() - 1);
                }
                open.append(", ").append(Character.toLowerCase(line.charAt(0))).append(line.substring(1));
                continue;
            }
            if (open != null) {
                scenarios.add(open.toString());
            }
            open = HEADING.matcher(line).matches() ? null : new StringBuilder(line);
        }
        if (open != null) {
            scenarios.add(open.toString());
        }
        return List.copyOf(scenarios);
    }

    /**
     * One requirement as the catalog holds it: its id and title, the file it is in, whether it is an
     * ask, a fingerprint of its title, story, and criteria, and its criteria.
     */
    public record Entry(String id, String title, String file, boolean ask, String wording, List<String> criteria) {

        public Entry {
            criteria = List.copyOf(criteria);
        }
    }

    /** Where a new ask goes: a file relative to the folder, and whether the catalog already includes it. */
    public record Placement(String file, boolean included) {
    }

    /** One requirement of a catalog reply, as the spec server is asked to write it. */
    public record Drafted(String title, String story, List<String> criteria) {

        public Drafted {
            criteria = List.copyOf(criteria);
        }
    }

    private void walk(String path, ObjectNode node) {
        Part part = new Part(path);
        this.parts.add(part);
        for (JsonNode requirement : node.path("requirements")) {
            this.items.add(Item.read(requirement, part));
        }
        for (JsonNode include : node.path("includes")) {
            resolve(parentOf(path), include.asString("")).ifPresent(this::visit);
        }
    }

    private void visit(String path) {
        if (this.files.contains(path)) {
            return;
        }
        this.files.add(path);
        Path file = this.directory.resolve(path);
        try {
            if (Files.isRegularFile(file) && inside(this.directory, file)) {
                walk(path, read(file));
            }
        }
        catch (IOException ex) {
            // An include that cannot be read is the spec server's validation issue; the rest still reads.
        }
    }

    private static ObjectNode read(Path file) throws IOException {
        JsonNode node;
        try {
            node = JSON.readTree(Files.readString(file));
        }
        catch (JacksonException ex) {
            throw new IOException("not a requirements document", ex);
        }
        if (!node.isObject()) {
            throw new IOException("not a requirements document");
        }
        return (ObjectNode) node;
    }

    /** Whether {@code file} is inside {@code folder} once links resolve. */
    private static boolean inside(Path folder, Path file) throws IOException {
        return file.toRealPath().startsWith(folder.toRealPath());
    }

    /**
     * {@code include} resolved against {@code dir}, both relative to the folder: {@code .} stays and
     * {@code ..} goes up a level. Empty when the path leaves the folder or names nothing.
     */
    private static Optional<String> resolve(String dir, String include) {
        List<String> segments = new ArrayList<>();
        if (!dir.isEmpty()) {
            segments.addAll(List.of(dir.split("/")));
        }
        for (String segment : include.replace('\\', '/').split("/")) {
            switch (segment) {
                case "", "." -> {
                }
                case ".." -> {
                    if (segments.isEmpty()) {
                        return Optional.empty();
                    }
                    segments.removeLast();
                }
                default -> segments.add(segment);
            }
        }
        return segments.isEmpty() ? Optional.empty() : Optional.of(String.join("/", segments));
    }

    private static String parentOf(String path) {
        int cut = path.lastIndexOf('/');
        return cut < 0 ? "" : path.substring(0, cut);
    }

    private String shown(String path) {
        return Path.of(this.folder, path).toString().replace('\\', '/');
    }

    private int count(Part part) {
        return (int) this.items.stream().filter(item -> item.part == part).count();
    }

    private Item find(String id) {
        String key = id == null ? "" : id.strip();
        return this.items.stream().filter(item -> !key.isEmpty() && item.id.equals(key)).findFirst().orElse(null);
    }

    private static int number(String id) {
        String digits = id.substring(id.lastIndexOf('-') + 1);
        return !digits.isEmpty() && digits.length() < 10 && digits.chars().allMatch(Character::isDigit)
                ? Integer.parseInt(digits) : 0;
    }

    private static String wording(Item item) {
        return TextDigest.sha256(item.title + "\n" + item.story + "\n" + String.join("\n", item.criteria))
                .substring(0, 16);
    }

    private static List<String> lines(String text) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n")) {
            String stripped = line.strip();
            if (!stripped.isEmpty()) {
                lines.add(stripped);
            }
        }
        return lines;
    }

    private static String storyOf(String block) {
        for (String line : lines(block)) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.contains("as a") && lower.contains("so that")) {
                return line;
            }
        }
        return "As a user, I want " + titleFrom(block.replaceAll("\\s+", " ")) + ", so that it is delivered.";
    }

    private static String titleOf(String story) {
        String clause = want(story).replaceFirst("(?i)^i want\\s+", "").strip();
        return titleFrom(clause.isEmpty() ? story : clause);
    }

    private static boolean architecturePicture(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("source-fingerprint:") || lower.startsWith("architecture of ");
    }

    /** The wanted behavior, between "I want" and "so that". */
    private static String want(String story) {
        String lower = story.toLowerCase(Locale.ROOT);
        int want = lower.indexOf("i want");
        if (want < 0) {
            return "";
        }
        int so = lower.indexOf("so that", want);
        return so < 0 ? story.substring(want) : story.substring(want, so);
    }

    private static String titleFrom(String request) {
        String clause = request.split("[.;\\n:]", 2)[0].strip();
        clause = clause.replaceFirst("^[0-9)\\-*.\\s]+", "").replaceAll("[,\\s]+$", "").strip();
        if (clause.length() > 72) {
            int cut = clause.lastIndexOf(' ', 72);
            clause = clause.substring(0, cut > 0 ? cut : 72).strip();
        }
        if (clause.isEmpty()) {
            return "Request";
        }
        return Character.toUpperCase(clause.charAt(0)) + clause.substring(1);
    }

    /** {@code title} as a file name: lowercase words joined by dashes, at most 48 characters. */
    private static String slug(String title) {
        String slug = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.length() > 48) {
            int cut = slug.lastIndexOf('-', 48);
            slug = slug.substring(0, cut > 0 ? cut : 48);
        }
        return slug.isEmpty() ? "request" : slug;
    }

    /** One file of the catalog: its path relative to the folder. */
    private record Part(String path) {
    }

    /** One of an ask's proposals: its number and title, its status, and why it is where it is. */
    private record Proposal(int number, String title, String status, String reason) {

        boolean open() {
            return "pending".equals(this.status);
        }

        boolean accepted() {
            return "accepted".equals(this.status);
        }

        boolean rejected() {
            return "rejected".equals(this.status);
        }
    }

    private static final class Item {

        private final Part part;

        private String id = "";

        private String title = "";

        private String story = "";

        private final List<String> criteria = new ArrayList<>();

        private String type = "";

        private String request = "";

        private final List<String> derived = new ArrayList<>();

        private final List<Proposal> proposals = new ArrayList<>();

        private boolean confirmed;

        private boolean ready;

        private String acceptedBy = "";

        private Item(Part part) {
            this.part = part;
        }

        private boolean isAsk() {
            return ASK.equals(this.type);
        }

        private static Item read(JsonNode node, Part part) {
            Item item = new Item(part);
            item.id = node.path("id").asString("");
            item.title = node.path("title").asString("");
            item.story = node.path("story").asString("");
            for (JsonNode criterion : node.path("acceptanceCriteria")) {
                item.criteria.add(criterion.asString(""));
            }
            item.type = node.path("type").asString("");
            item.request = node.path("request").asString("");
            for (JsonNode child : node.path("derived")) {
                item.derived.add(child.asString(""));
            }
            for (JsonNode proposal : node.path("proposals")) {
                item.proposals.add(new Proposal(proposal.path("number").asInt(), proposal.path("title").asString(""),
                        proposal.path("status").asString(""), proposal.path("reason").asString("")));
            }
            item.confirmed = node.path("decomposition").path("confirmed").asBoolean(false);
            item.ready = node.path("decomposition").path("ready").asBoolean(false);
            item.acceptedBy = node.path("acceptance").path("by").asString("");
            return item;
        }
    }
}
