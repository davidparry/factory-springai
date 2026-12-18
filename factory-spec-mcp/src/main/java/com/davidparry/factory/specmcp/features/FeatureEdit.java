package com.davidparry.factory.specmcp.features;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.davidparry.factory.specmcp.catalog.ProjectFiles;
import com.davidparry.factory.specmcp.catalog.ProjectPaths;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.Words;
import com.davidparry.factory.specmcp.rules.Ids;

import io.cucumber.messages.types.Examples;
import io.cucumber.messages.types.Feature;
import io.cucumber.messages.types.Location;
import io.cucumber.messages.types.Scenario;
import io.cucumber.messages.types.Step;
import io.cucumber.messages.types.Tag;

/**
 * Feature files written by the tools rather than by hand: a new file holding only its feature line, and
 * scenarios added, changed and removed one at a time, each tagged with the requirement it covers. An edit
 * touches only the lines of its own scenario, so comments, narrative and every other scenario stay as they
 * were, and the file is parsed again before it is written, so an edit never leaves Gherkin that Cucumber
 * cannot read.
 */
public final class FeatureEdit {

    private static final Pattern STEP = Pattern.compile("(?:Given|When|Then|And|But|\\*) \\S.*");

    private static final String SCENARIO_INDENT = "  ";

    private final Path root;

    private final ProjectFiles files;

    /** The feature files of the project at {@code root}, a real path. */
    public FeatureEdit(Path root) {
        this.root = root;
        this.files = new ProjectFiles(root);
    }

    /** One scenario's lines, numbered from 1: where its tags start, its keyword, its steps and its last line. */
    private record Span(String name, int start, int keyword, int firstStep, int stepsEnd, int end, List<Tag> tags) {
    }

    /** A feature file as read for an edit. */
    private record Loaded(String path, List<String> lines, String newline, List<Span> spans, FeatureDoc doc) {

        Optional<Span> scenario(String name) {
            return this.spans.stream().filter(span -> span.name().equals(name)).findFirst();
        }

        Span existing(String name) {
            return scenario(name).orElseThrow(() -> new SpecException(this.path + ": no scenario named \"" + name
                    + "\". Call feature_read to see its scenarios."));
        }

        String scenarioIndent() {
            return this.spans.stream().findFirst().map(span -> indentation(this.lines.get(span.keyword() - 1)))
                .orElse(SCENARIO_INDENT);
        }

        String stepIndent() {
            return this.spans.stream().filter(span -> span.firstStep() > 0).findFirst()
                .map(span -> indentation(this.lines.get(span.firstStep() - 1)))
                .orElseGet(() -> scenarioIndent() + SCENARIO_INDENT);
        }
    }

    /** Create the feature file {@code path} holding only the feature line for {@code name}. */
    public Map<String, Object> create(String path, String name) {
        String title = oneLine("name", name);
        if (!path.endsWith(".feature")) {
            throw new SpecException(path + ": a feature file's name ends in .feature.");
        }
        if (ProjectPaths.confine(this.root, path).isEmpty()) {
            throw new SpecException(path + ": resolves outside the project root.");
        }
        if (Arrays.stream(path.split("/")).anyMatch(part -> part.startsWith(".") || ProjectFeatures.SKIPPED.contains(part))) {
            throw new SpecException(path + ": feature files are read only outside hidden directories and build output; "
                    + "choose another path.");
        }
        if (this.files.exists(path)) {
            throw new SpecException(path + ": already exists. Call feature_read to see it.");
        }
        this.files.write(path, "Feature: " + title + "\n");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("path", path);
        body.put("name", title);
        body.put("nextStep", "Call scenario_add to add a scenario tagged with the requirement it covers.");
        return body;
    }

    /** Append the scenario {@code name}, tagged with {@code req}, of {@code steps} to {@code feature}. */
    public Map<String, Object> addScenario(String feature, String req, String name, List<String> steps) {
        Loaded file = load(feature);
        String tag = tag(req);
        String title = oneLine("name", name);
        List<String> written = steps(steps);
        if (file.scenario(title).isPresent()) {
            throw new SpecException(feature + ": a scenario named \"" + title
                    + "\" already exists. Call scenario_update to change it.");
        }
        List<String> block = new ArrayList<>();
        block.add(file.scenarioIndent() + tag);
        block.add(file.scenarioIndent() + "Scenario: " + title);
        written.forEach(step -> block.add(file.stepIndent() + step));
        List<String> lines = new ArrayList<>(file.lines());
        int last = IntStream.range(0, lines.size()).filter(i -> !Words.isBlank(lines.get(i))).max().getAsInt();
        boolean closing = !file.doc().trailing().isEmpty();
        int at = closing ? last - file.doc().trailing().size() + 1 : last + 1;
        if (!Words.isBlank(lines.get(at - 1))) {
            block.addFirst("");
        }
        if (closing) {
            block.add("");
        }
        lines.addAll(at, block);
        write(file, lines);
        return scenario(feature, title, tag, written, "Call step_definitions_find to see which steps lack a definition.");
    }

    /** Give the scenario {@code name} in {@code feature} the tag of {@code req}, the steps {@code steps}, or both. */
    public Map<String, Object> updateScenario(String feature, String name, String req, List<String> steps) {
        Loaded file = load(feature);
        Span span = file.existing(name);
        if (req == null && steps == null) {
            throw new SpecException("Give req, steps or both: nothing would change.");
        }
        List<String> lines = new ArrayList<>(file.lines());
        List<String> written = steps == null ? null : steps(steps);
        String tag = req == null ? null : tag(req);
        if (written != null) {
            boolean none = span.firstStep() < 0;
            String indent = none ? file.stepIndent() : indentation(lines.get(span.firstStep() - 1));
            int from = none ? span.keyword() : span.firstStep() - 1;
            lines.subList(from, none ? from : span.stepsEnd()).clear();
            lines.addAll(from, written.stream().map(step -> indent + step).toList());
        }
        if (tag != null) {
            Optional<Tag> current = span.tags().stream().filter(found -> Ids.isIdShape(found.getName().substring(1)))
                .findFirst();
            if (current.isPresent()) {
                int index = line(current.get().getLocation()) - 1;
                lines.set(index, lines.get(index).replaceFirst("(?<=^|\\s)" + Pattern.quote(current.get().getName())
                        + "(?=\\s|$)", Matcher.quoteReplacement(tag)));
            }
            else {
                lines.add(span.keyword() - 1, indentation(lines.get(span.keyword() - 1)) + tag);
            }
        }
        FeatureDoc doc = write(file, lines);
        ScenarioDoc updated = doc.scenarios().stream().filter(scenario -> scenario.name().equals(name)).findFirst()
            .orElseThrow();
        return scenario(feature, name, updated.tags().stream().filter(found -> Ids.isIdShape(found.substring(1)))
            .findFirst().orElse(null), updated.steps(), "Call step_definitions_find to see which steps lack a definition.");
    }

    /** Remove the scenario {@code name} from {@code feature}. */
    public Map<String, Object> deleteScenario(String feature, String name) {
        Loaded file = load(feature);
        Span span = file.existing(name);
        List<String> lines = new ArrayList<>(file.lines());
        int from = span.start() - 1;
        while (Words.isBlank(lines.get(from - 1))) {
            from--;
        }
        lines.subList(from, span.end()).clear();
        FeatureDoc doc = write(file, lines);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("feature", feature);
        body.put("deleted", name);
        body.put("scenarios", doc.scenarios().size());
        body.put("nextStep", "Call validate_spec: a requirement whose only scenario this was has none now.");
        return body;
    }

    private Loaded load(String feature) {
        if (!feature.endsWith(".feature")) {
            throw new SpecException(feature + ": not a feature file; its name ends in .feature.");
        }
        String content = this.files.read(feature)
            .orElseThrow(() -> new SpecException(feature + ": no such feature file. Call feature_create first."));
        Feature parsed = Gherkin.feature(feature, content);
        List<Span> spans = parsed.getChildren().stream().flatMap(child -> child.getScenario().stream())
            .map(FeatureEdit::span).toList();
        return new Loaded(feature, Words.lines(content), content.contains("\r\n") ? "\r\n" : "\n", spans,
                Gherkin.doc(feature, content, parsed));
    }

    private FeatureDoc write(Loaded file, List<String> lines) {
        String content = String.join(file.newline(), lines) + file.newline();
        FeatureDoc doc;
        try {
            doc = Gherkin.parse(file.path(), content);
        }
        catch (SpecException ex) {
            throw new SpecException("The edit was not written: it would leave " + ex.getMessage());
        }
        this.files.write(file.path(), content);
        return doc;
    }

    private static Map<String, Object> scenario(String feature, String name, String tag, List<String> steps,
            String nextStep) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("feature", feature);
        body.put("scenario", name);
        body.put("tag", tag);
        body.put("steps", steps);
        body.put("nextStep", nextStep);
        return body;
    }

    private static Span span(Scenario scenario) {
        int keyword = line(scenario.getLocation());
        int start = IntStream.concat(scenario.getTags().stream().mapToInt(tag -> line(tag.getLocation())),
                IntStream.of(keyword)).min().getAsInt();
        int firstStep = scenario.getSteps().stream().mapToInt(step -> line(step.getLocation())).findFirst().orElse(-1);
        int stepsEnd = scenario.getSteps().stream().mapToInt(FeatureEdit::stepEnd).max().orElse(keyword);
        int end = IntStream.concat(IntStream.of(stepsEnd), scenario.getExamples().stream().mapToInt(FeatureEdit::examplesEnd))
            .max().getAsInt();
        return new Span(scenario.getName(), start, keyword, firstStep, stepsEnd, end, scenario.getTags());
    }

    private static int stepEnd(Step step) {
        int table = step.getDataTable().stream().flatMap(found -> found.getRows().stream())
            .mapToInt(row -> line(row.getLocation())).max().orElse(0);
        int doc = step.getDocString().map(found -> line(found.getLocation()) + (int) found.getContent().lines().count() + 1)
            .orElse(0);
        return Math.max(line(step.getLocation()), Math.max(table, doc));
    }

    private static int examplesEnd(Examples examples) {
        return IntStream.concat(IntStream.of(line(examples.getLocation())),
                Stream.concat(examples.getTableHeader().stream(), examples.getTableBody().stream())
                    .mapToInt(row -> line(row.getLocation())))
            .max().getAsInt();
    }

    private static int line(Location location) {
        return location.getLine();
    }

    private static String tag(String req) {
        String id = req.startsWith("@") ? req.substring(1) : req;
        if (!Ids.isIdShape(id)) {
            throw new SpecException("req \"" + req + "\" is not a requirement id such as REQ-001.");
        }
        return "@" + id;
    }

    private static List<String> steps(List<String> steps) {
        if (steps.isEmpty()) {
            throw new SpecException("steps: give at least one Gherkin step, such as \"Given an empty cart\".");
        }
        return steps.stream().map(step -> {
            String trimmed = Words.trim(step);
            if (!STEP.matcher(trimmed).matches()) {
                throw new SpecException("steps: \"" + step + "\" is not one Gherkin step; start it with Given, When, "
                        + "Then, And or But and keep it on one line.");
            }
            return trimmed;
        }).toList();
    }

    private static String oneLine(String field, String value) {
        String trimmed = Words.trim(value);
        if (trimmed.isEmpty() || trimmed.contains("\n") || trimmed.contains("\r")) {
            throw new SpecException(field + ": give a name on one line.");
        }
        return trimmed;
    }

    private static String indentation(String line) {
        return line.substring(0, line.length() - Words.trimLeading(line).length());
    }
}
