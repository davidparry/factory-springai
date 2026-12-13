package com.davidparry.factory.domain.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.memory.TextDigest;

/**
 * The requirements catalog a checkout holds at {@code requirements/requirements.json}. The shape
 * is the one the spec harness writes: a project, a description, and requirements that are either
 * an ask (the person's request, kept verbatim) or one actionable business requirement derived
 * from it. Each derived requirement is one behavior, small enough to implement and to review.
 * The methods here are the deterministic half of that loop. The model supplies the wording, and
 * it uses the architecture overview and the existing design to keep a behavior that belongs on
 * this project. These methods number the ids, link a child to its ask, and report the same
 * structural and wording findings the harness reports, so the model can reword and ask again.
 */
public final class SpecDocument {

    static final String ASK = "ask_requirement";

    static final String ACTIONABLE = "actionable_requirement";

    /** A requirement the technical design adds, after the business requirements are already there. */
    static final String TECHNICAL = "technical_requirement";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final Pattern ID = Pattern.compile("^[A-Z][A-Z0-9]*-\\d+$");

    private static final Pattern AMBIGUOUS = Pattern.compile(
            "(?i)\\b(should|could|might|handles?|properly|appropriately|quickly|easily|robust|user-friendly|etc)\\b");

    private static final Pattern WHEN = Pattern.compile("(?i)\\bwhen\\b");

    private static final Pattern THEN = Pattern.compile("(?i)\\bthen\\b");

    private static final Pattern EDGE = Pattern.compile(
            "(?i)\\b(empty|blank|invalid|negative|error|missing|null|nan|exceptions?|rejected|refused|fails?|failure)\\b");

    private static final Pattern JOINED = Pattern.compile("(?i)\\b(and|or)\\b");

    private static final String SPLIT = "break it into its own requirement so each can be implemented and looked at";

    private static final Pattern CONCRETE = Pattern.compile(
            "[0-9]|\"[^\"]*\"|(?i)\\b(nan|null|nil|none|undefined|true|false|empty|blank|zero|errors?|exceptions?|"
                    + "invalid|rejected|refused|denied|fails?|failed|failure|throws?|thrown|raises?|raised|valid|"
                    + "accepted|allowed|permitted|matches|matched)\\b|[A-Z][A-Za-z]*(?:Exception|Error)");

    private final String project;

    private final List<Item> items = new ArrayList<>();

    private String description = "";

    private boolean changed;

    private SpecDocument(String project) {
        this.project = project;
    }

    /** The catalog at {@code catalog}, or an empty one when the file is not there yet. */
    public static SpecDocument load(Path catalog, String project) throws IOException {
        SpecDocument document = new SpecDocument(project);
        if (!Files.isRegularFile(catalog)) {
            return document;
        }
        JsonNode root = JSON.readTree(Files.readString(catalog));
        if (!root.isObject()) {
            throw new IOException("not a requirements document");
        }
        document.description = root.path("description").asString("");
        for (JsonNode node : root.path("requirements")) {
            document.items.add(Item.read(node));
        }
        return document;
    }

    /** Writes this catalog. A directory that is not there yet is created. */
    public void store(Path catalog) throws IOException {
        Files.createDirectories(catalog.getParent());
        Files.writeString(catalog, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(json()));
    }

    public boolean changed() {
        return this.changed;
    }

    /**
     * Writes {@code criteria} as business requirements when this catalog has none yet. The person's
     * request is the ask. A criterion whose first line is a story and whose other lines are
     * Given/When/Then becomes one requirement. A catalog the tools already filled is left as they
     * wrote it.
     */
    public void capture(String request, List<CatalogDraft.Criterion> criteria) {
        if (criteria == null || criteria.isEmpty()) {
            return;
        }
        if (this.items.stream().anyMatch(item -> ACTIONABLE.equals(item.type))) {
            return;
        }
        String text = businessRequest(request);
        if (text.isBlank()) {
            text = firstText(criteria);
        }
        if (text.isBlank() || architecturePicture(text)) {
            return;
        }
        ask(text);
        for (CatalogDraft.Criterion criterion : criteria) {
            String block = criterion == null || criterion.text() == null ? "" : criterion.text().strip();
            if (block.isEmpty()) {
                continue;
            }
            String story = storyOf(block);
            create(titleOf(story), story, criteriaOf(block, story));
        }
    }

    /**
     * Records the person's request as an ask. The same text is not recorded twice. The architecture
     * overview and the existing design stay out of the ask; they are how the catalog decides which
     * business behaviors belong on this project.
     */
    public String ask(String request) {
        String text = request == null ? "" : request.strip();
        if (text.isEmpty()) {
            return "The request is empty.";
        }
        if (architecturePicture(text)) {
            return "Record the person's request. Leave the architecture overview and the design out of the ask.";
        }
        for (Item item : this.items) {
            if (item.isAsk() && text.equals(item.request)) {
                return item.id + " recorded.";
            }
        }
        Item ask = new Item();
        ask.id = nextId("ASK");
        ask.type = ASK;
        ask.status = "pending";
        ask.title = titleFrom(text);
        ask.story = "As a requester, I want \"" + text.replaceAll("[. ]+$", "")
                + "\" so that every requirement derived from it is delivered.";
        ask.request = text;
        ask.decomposition = new Decomposition("automatic", "open", fingerprint(text), false);
        this.items.add(ask);
        refreshAsk(ask);
        this.description = text;
        this.changed = true;
        return ask.id + " recorded.";
    }

    /** Adds one actionable requirement under the latest ask. */
    public String create(String title, String story, String criteria) {
        Item ask = latestAsk();
        if (ask == null) {
            return "Call requirement_ask before requirement_create.";
        }
        String named = title == null ? "" : title.strip();
        String told = story == null ? "" : story.strip();
        List<String> lines = lines(criteria);
        if (named.isEmpty() || told.isEmpty() || lines.isEmpty()) {
            return "A requirement needs a title, a story, and at least one acceptance criterion.";
        }
        Item child = new Item();
        child.id = nextId("REQ");
        child.type = ACTIONABLE;
        child.status = "pending";
        child.title = named;
        child.story = told;
        child.criteria = lines;
        child.parent = ask.id;
        child.acceptance = fingerprint(named + "\n" + told + "\n" + String.join("\n", lines));
        ask.derived.add(child.id);
        this.items.add(child);
        refreshAsk(ask);
        this.changed = true;
        String review = refine(child.id);
        return child.id + " recorded.\n" + review;
    }

    /**
     * Adds technical requirements under the latest ask. Each one keeps the given, when and then the
     * design supplied. The returned ids are the ones written into the catalog, in the same order.
     */
    public List<String> addTechnical(List<Addition> additions) {
        List<String> ids = new ArrayList<>();
        if (additions == null) {
            return ids;
        }
        for (Addition addition : additions) {
            String id = addTechnical(addition);
            if (!id.isBlank()) {
                ids.add(id);
            }
        }
        return List.copyOf(ids);
    }

    private String addTechnical(Addition addition) {
        Item ask = latestAsk();
        if (ask == null || addition == null) {
            return "";
        }
        String title = addition.title() == null ? "" : addition.title().strip();
        String story = addition.story() == null ? "" : addition.story().strip();
        String given = addition.given() == null ? "" : addition.given().strip();
        String when = addition.when() == null ? "" : addition.when().strip();
        String then = addition.then() == null ? "" : addition.then().strip();
        if (title.isEmpty() || story.isEmpty() || given.isEmpty() || when.isEmpty() || then.isEmpty()) {
            return "";
        }
        Item child = new Item();
        child.id = nextId("REQ");
        child.type = TECHNICAL;
        child.status = "pending";
        child.title = title;
        child.story = story;
        child.criteria = new ArrayList<>(List.of("Given " + given + ", when " + when + ", then " + then));
        child.parent = ask.id;
        child.acceptance = fingerprint(title + "\n" + story + "\n" + String.join("\n", child.criteria));
        ask.derived.add(child.id);
        this.items.add(child);
        refreshAsk(ask);
        this.changed = true;
        return child.id;
    }

    /** One technical requirement the design step adds to the catalog. */
    public record Addition(String title, String story, String given, String when, String then) {
    }

    /** Replaces the wording of one requirement. A blank field keeps what is already there. */
    public String reword(String id, String title, String story, String criteria) {
        Item item = find(id);
        if (item == null) {
            return "No requirement with id '" + (id == null ? "" : id.strip()) + "'.";
        }
        String named = title == null ? "" : title.strip();
        String told = story == null ? "" : story.strip();
        List<String> lines = criteria == null || criteria.isBlank() ? List.of() : lines(criteria);
        if (named.isEmpty() && told.isEmpty() && lines.isEmpty()) {
            return "Name the title, the story, or the criteria to change.";
        }
        if (!named.isEmpty()) {
            item.title = named;
        }
        if (!told.isEmpty()) {
            item.story = told;
        }
        if (!lines.isEmpty()) {
            item.criteria = lines;
        }
        item.acceptance = fingerprint(item.title + "\n" + item.story + "\n" + String.join("\n", item.criteria));
        Item ask = item.isAsk() ? item : parentOf(item);
        if (ask != null) {
            refreshAsk(ask);
        }
        this.changed = true;
        return item.id + " reworded.\n" + refine(item.id);
    }

    /** Structural findings, or {@code valid}. */
    public String validate() {
        List<String> issues = new ArrayList<>();
        if (this.project == null || this.project.isBlank()) {
            issues.add("spec: the project name is missing");
        }
        if (this.items.isEmpty()) {
            issues.add("spec: the requirements array is missing or empty");
            return String.join("\n", issues);
        }
        List<String> seen = new ArrayList<>();
        for (Item item : this.items) {
            validate(item, seen, issues);
        }
        link(issues);
        return issues.isEmpty() ? "valid" : String.join("\n", issues);
    }

    /** Wording findings for one requirement, or {@code clean}. */
    public String refine(String id) {
        Item item = find(id);
        if (item == null) {
            return "No requirement with id '" + (id == null ? "" : id.strip()) + "'.";
        }
        List<String> findings = new ArrayList<>();
        String story = item.story.toLowerCase(Locale.ROOT);
        if (!story.contains("as a")) {
            findings.add("story: missing the actor - start with 'As a ...' so we know who this is for");
        }
        if (!story.contains("so that")) {
            findings.add("story: missing the why - finish with 'so that ...' so the value is explicit");
        }
        if (!item.isAsk() && joinsBehaviors(item.title)) {
            findings.add("title: names more than one behavior - " + SPLIT);
        }
        if (!item.isAsk() && joinsBehaviors(want(item.story))) {
            findings.add("story: names more than one behavior - " + SPLIT);
        }
        ambiguous(item.story, "story", findings);
        int behaviors = 0;
        for (String criterion : item.criteria) {
            if (WHEN.matcher(criterion).results().count() > 1) {
                findings.add("criterion \"" + criterion + "\": covers more than one action - split it so each "
                        + "criterion has a single When");
            }
            Matcher then = THEN.matcher(criterion);
            int start = -1;
            while (then.find()) {
                start = then.start();
            }
            if (start >= 0 && !CONCRETE.matcher(criterion.substring(start)).find()) {
                findings.add("criterion \"" + criterion + "\": the outcome is not concrete - state the exact "
                        + "expected value after 'then'");
            }
            ambiguous(criterion, "criterion \"" + criterion + "\"", findings);
            if (DesignQuestions.asks(criterion)) {
                findings.add("criterion \"" + criterion + "\": states how to build it - say what the person gets, "
                        + "and leave the endpoint, the status code, and the dependency for a later phase");
            }
            if (!edge(criterion)) {
                behaviors++;
            }
        }
        if (!item.isAsk() && behaviors > 1) {
            findings.add("criteria: states more than one business behavior - " + SPLIT);
        }
        if (!item.criteria.isEmpty() && item.criteria.stream().noneMatch(line -> EDGE.matcher(line).find()
                || line.contains("\"\""))) {
            findings.add("criteria: only happy paths - add at least one edge case (empty, invalid, or error input)");
        }
        return findings.isEmpty() ? "clean" : String.join("\n", findings);
    }

    /** Marks the latest ask complete once every derived requirement is present and the catalog is valid. */
    public String decide() {
        Item ask = latestAsk();
        if (ask == null) {
            return "Call requirement_ask before requirement_decide.";
        }
        if (ask.derived.isEmpty()) {
            return ask.id + " has no derived requirement.";
        }
        String structural = validate();
        if (!"valid".equals(structural)) {
            return structural;
        }
        for (String child : ask.derived) {
            String wording = refine(child);
            if (!"clean".equals(wording)) {
                return child + "\n" + wording;
            }
        }
        if (ask.decomposition.ready) {
            return ask.id + " is ready.";
        }
        ask.decomposition = new Decomposition("automatic", "complete", fingerprint(ask.request), true);
        this.changed = true;
        return ask.id + " is ready.";
    }

    /** One line per requirement: id, kind, status, title. */
    public String list() {
        if (this.items.isEmpty()) {
            return "The catalog has no requirements.";
        }
        List<String> lines = new ArrayList<>();
        for (Item item : this.items) {
            lines.add(item.id + " " + (item.isAsk() ? "ask" : "requirement") + " " + item.status + " " + item.title);
        }
        return String.join("\n", lines);
    }

    private void validate(Item item, List<String> seen, List<String> issues) {
        String id = item.id;
        if (!ID.matcher(id).matches()) {
            issues.add(id + ": id must look like REQ-007 (uppercase prefix, dash, number)");
        }
        if (seen.contains(id)) {
            issues.add(id + ": duplicate id - every requirement needs its own");
        }
        else {
            seen.add(id);
        }
        if (item.title.isBlank()) {
            issues.add(id + ": title is missing");
        }
        if (item.story.isBlank()) {
            issues.add(id + ": user story is missing");
        }
        if (item.criteria.isEmpty()) {
            issues.add(id + ": at least one acceptance criterion is required");
        }
        for (String criterion : item.criteria) {
            String lower = criterion.toLowerCase(Locale.ROOT);
            if (!lower.contains("given") || !lower.contains("when") || !lower.contains("then")) {
                issues.add(id + ": criterion \"" + criterion + "\" must be phrased Given/When/Then");
            }
        }
        if (!item.status.equalsIgnoreCase("pending") && !item.status.equalsIgnoreCase("implemented")) {
            issues.add(id + ": status must be 'pending' or 'implemented'");
        }
        if (item.type != null && !ASK.equals(item.type) && !ACTIONABLE.equals(item.type)
                && !TECHNICAL.equals(item.type)) {
            issues.add(id + ": type must be '" + ASK + "', '" + ACTIONABLE + "' or '" + TECHNICAL + "'");
        }
        if (item.isAsk()) {
            if (item.request.isBlank()) {
                issues.add(id + ": an ask must keep its original request text");
            }
            if (item.decomposition == null) {
                issues.add(id + ": an ask must record its decomposition");
            }
            return;
        }
        if (!item.derived.isEmpty()) {
            issues.add(id + ": derived, proposals, and questions belong on an " + ASK);
        }
        if (item.status.equalsIgnoreCase("implemented") && item.featureFile.isBlank()) {
            issues.add(id + ": implemented requirements must name their featureFile");
        }
    }

    private void link(List<String> issues) {
        for (Item item : this.items) {
            if (item.parent.isBlank()) {
                continue;
            }
            Item parent = find(item.parent);
            if (parent == null) {
                issues.add(item.id + ": parent " + item.parent + " is not in the spec");
            }
            else if (!parent.isAsk()) {
                issues.add(item.id + ": parent " + item.parent + " is not an " + ASK);
            }
            else if (!parent.derived.contains(item.id)) {
                issues.add(item.id + ": names " + item.parent + " as its parent but " + item.parent
                        + " does not list it under derived");
            }
        }
        for (Item item : this.items) {
            if (!item.isAsk()) {
                continue;
            }
            for (String child : item.derived) {
                Item found = find(child);
                if (found == null) {
                    issues.add(item.id + ": derived requirement " + child + " is not in the spec");
                }
                else if (!item.id.equals(found.parent)) {
                    issues.add(item.id + ": lists " + child + " under derived but " + child
                            + " does not name it as parent");
                }
            }
        }
    }

    private void refreshAsk(Item ask) {
        List<String> criteria = new ArrayList<>();
        for (String childId : ask.derived) {
            Item child = find(childId);
            if (child == null) {
                continue;
            }
            criteria.add("Given the ask " + ask.id + ", when " + child.id + " \"" + child.title
                    + "\" is implemented, then the derived requirement " + child.id
                    + " has the status \"implemented\"");
        }
        criteria.add("Given the ask " + ask.id
                + " with a derived requirement still pending, when delivery of " + ask.id
                + " is requested, then it is refused with \"is still pending\"");
        ask.criteria = criteria;
    }

    private Item latestAsk() {
        Item ask = null;
        for (Item item : this.items) {
            if (item.isAsk()) {
                ask = item;
            }
        }
        return ask;
    }

    private Item parentOf(Item child) {
        return child.parent.isBlank() ? null : find(child.parent);
    }

    private Item find(String id) {
        if (id == null) {
            return null;
        }
        String key = id.strip();
        for (Item item : this.items) {
            if (item.id.equals(key)) {
                return item;
            }
        }
        return null;
    }

    private String nextId(String prefix) {
        int max = 0;
        int width = 3;
        for (Item item : this.items) {
            int dash = item.id.lastIndexOf('-');
            if (dash <= 0 || !item.id.substring(0, dash).equals(prefix)) {
                continue;
            }
            String digits = item.id.substring(dash + 1);
            if (!digits.chars().allMatch(Character::isDigit) || digits.isEmpty()) {
                continue;
            }
            max = Math.max(max, Integer.parseInt(digits));
            width = Math.max(width, digits.length());
        }
        return prefix + "-" + String.format(Locale.ROOT, "%0" + width + "d", max + 1);
    }

    private static List<String> lines(String criteria) {
        if (criteria == null || criteria.isBlank()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        for (String line : criteria.split("\n")) {
            String text = line.strip();
            if (!text.isEmpty()) {
                lines.add(text);
            }
        }
        return List.copyOf(lines);
    }

    private static String businessRequest(String request) {
        String text = request == null ? "" : request.strip();
        if (!architecturePicture(text)) {
            return text;
        }
        int split = text.lastIndexOf("\n\n");
        return split < 0 ? "" : text.substring(split + 2).strip();
    }

    private static String firstText(List<CatalogDraft.Criterion> criteria) {
        for (CatalogDraft.Criterion criterion : criteria) {
            if (criterion != null && criterion.text() != null && !criterion.text().isBlank()) {
                return criterion.text().strip();
            }
        }
        return "";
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

    private static String criteriaOf(String block, String story) {
        List<String> givens = new ArrayList<>();
        for (String line : lines(block)) {
            if (!line.equals(story)) {
                givens.add(line);
            }
        }
        if (givens.isEmpty()) {
            givens.add("Given the request, when it is met, then the outcome is \"" + titleFrom(story) + "\"");
        }
        return String.join("\n", givens);
    }

    private static String titleOf(String story) {
        String clause = want(story).replaceFirst("(?i)^i want\\s+", "").strip();
        return titleFrom(clause.isEmpty() ? story : clause);
    }

    private static boolean architecturePicture(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("source-fingerprint:") || lower.startsWith("architecture of ");
    }

    /** The wanted behavior, between "I want" and "so that". A conjunction there is two behaviors. */
    private static String want(String story) {
        String lower = story.toLowerCase(Locale.ROOT);
        int want = lower.indexOf("i want");
        if (want < 0) {
            return "";
        }
        int so = lower.indexOf("so that", want);
        return so < 0 ? story.substring(want) : story.substring(want, so);
    }

    private static boolean joinsBehaviors(String text) {
        return JOINED.matcher(text).find();
    }

    private static boolean edge(String criterion) {
        return EDGE.matcher(criterion).find() || criterion.contains("\"\"");
    }

    private static void ambiguous(String text, String where, List<String> findings) {
        Matcher matcher = AMBIGUOUS.matcher(text);
        List<String> words = new ArrayList<>();
        while (matcher.find()) {
            String word = matcher.group().toLowerCase(Locale.ROOT);
            if (!words.contains(word)) {
                words.add(word);
                findings.add(where + ": '" + word + "' is ambiguous - "
                        + (where.equals("story") ? "describe the observable behavior instead"
                                : "state exactly what happens"));
            }
        }
    }

    private static String titleFrom(String request) {
        String clause = request.split("[.;\\n:]", 2)[0].strip();
        clause = clause.replaceFirst("^[0-9)\\-*.\\s]+", "").strip();
        if (clause.length() > 72) {
            int cut = clause.lastIndexOf(' ', 72);
            clause = clause.substring(0, cut > 0 ? cut : 72).strip();
        }
        if (clause.isEmpty()) {
            return "Request";
        }
        return Character.toUpperCase(clause.charAt(0)) + clause.substring(1);
    }

    private static String fingerprint(String text) {
        return TextDigest.sha256(text).substring(0, 16);
    }

    private ObjectNode json() {
        ObjectNode root = JSON.createObjectNode();
        root.put("project", this.project);
        if (!this.description.isBlank()) {
            root.put("description", this.description);
        }
        ArrayNode requirements = root.putArray("requirements");
        for (Item item : this.items) {
            requirements.add(item.json());
        }
        return root;
    }

    private static final class Item {

        private String id = "";

        private String title = "";

        private String status = "pending";

        private String story = "";

        private List<String> criteria = new ArrayList<>();

        private String type;

        private String request = "";

        private String parent = "";

        private final List<String> derived = new ArrayList<>();

        private String featureFile = "";

        private Decomposition decomposition;

        private String acceptance = "";

        private boolean isAsk() {
            return ASK.equals(this.type);
        }

        private static Item read(JsonNode node) {
            Item item = new Item();
            item.id = node.path("id").asString("");
            item.title = node.path("title").asString("");
            item.status = node.path("status").asString("");
            item.story = node.path("story").asString("");
            for (JsonNode criterion : node.path("acceptanceCriteria")) {
                item.criteria.add(criterion.asString(""));
            }
            if (node.hasNonNull("type")) {
                item.type = node.path("type").asString("");
            }
            item.request = node.path("request").asString("");
            item.parent = node.path("parent").asString("");
            for (JsonNode child : node.path("derived")) {
                item.derived.add(child.asString(""));
            }
            item.featureFile = node.path("featureFile").asString("");
            if (node.hasNonNull("decomposition")) {
                JsonNode decomposition = node.path("decomposition");
                item.decomposition = new Decomposition(decomposition.path("mode").asString(""),
                        decomposition.path("state").asString(""), decomposition.path("fingerprint").asString(""),
                        decomposition.path("ready").asBoolean(false));
            }
            if (node.hasNonNull("acceptance")) {
                item.acceptance = node.path("acceptance").path("wording").asString("");
            }
            return item;
        }

        private ObjectNode json() {
            ObjectNode node = JSON.createObjectNode();
            node.put("id", this.id);
            node.put("title", this.title);
            node.put("status", this.status);
            node.put("story", this.story);
            ArrayNode criteria = node.putArray("acceptanceCriteria");
            this.criteria.forEach(criteria::add);
            if (this.type != null) {
                node.put("type", this.type);
            }
            if (!this.request.isBlank()) {
                node.put("request", this.request);
            }
            if (!this.parent.isBlank()) {
                node.put("parent", this.parent);
            }
            if (!this.derived.isEmpty()) {
                ArrayNode derived = node.putArray("derived");
                this.derived.forEach(derived::add);
            }
            if (!this.featureFile.isBlank()) {
                node.put("featureFile", this.featureFile);
            }
            if (this.decomposition != null) {
                ObjectNode decomposition = node.putObject("decomposition");
                decomposition.put("mode", this.decomposition.mode);
                decomposition.put("state", this.decomposition.state);
                decomposition.put("confirmed", false);
                decomposition.put("fingerprint", this.decomposition.fingerprint);
                decomposition.put("ready", this.decomposition.ready);
            }
            if (!this.acceptance.isBlank()) {
                ObjectNode acceptance = node.putObject("acceptance");
                acceptance.put("by", "user");
                acceptance.put("wording", this.acceptance);
            }
            return node;
        }
    }

    private record Decomposition(String mode, String state, String fingerprint, boolean ready) {
    }
}
