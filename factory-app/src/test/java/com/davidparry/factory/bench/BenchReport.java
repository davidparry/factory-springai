package com.davidparry.factory.bench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * Writes what one suite saw under {@code target/agent-bench}: {@code registry.md} with every agent,
 * how it runs, what its cases cover and whether this suite ran it; and for each agent it ran a
 * markdown summary by label and one JSON line per run, both named {@code <suite>-<model>}.
 */
public final class BenchReport {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path root;

    private final BenchManifest.Suite suite;

    private final long seed;

    private final Map<AgentId, List<Row>> rows = new LinkedHashMap<>();

    private final Map<AgentId, String> skipped = new LinkedHashMap<>();

    public BenchReport(Path root, BenchManifest.Suite suite, long seed) {
        this.root = root;
        this.suite = suite;
        this.seed = seed;
    }

    /** One run of one case: its checks, which repeat it was, and the fact checker's view when one was asked. */
    public record Row(CaseChecks.Result result, int repeat, String factCheck) {
    }

    /** Per label: how many runs there were, how many passed, and the floor the manifest sets, if any. */
    public record LabelShare(String label, int runs, int passed, Double floor) {

        public double share() {
            return this.runs == 0 ? 1.0 : (double) this.passed / this.runs;
        }

        public boolean met() {
            return this.floor == null || share() >= this.floor;
        }
    }

    public synchronized void skipped(BenchEntry entry, String reason) {
        this.skipped.put(entry.id(), reason);
    }

    public synchronized void add(BenchEntry entry, Row row) {
        this.rows.computeIfAbsent(entry.id(), id -> new ArrayList<>()).add(row);
    }

    /** The runs of {@code entry} so far. */
    public synchronized List<Row> rows(BenchEntry entry) {
        return List.copyOf(this.rows.getOrDefault(entry.id(), List.of()));
    }

    /**
     * Each label's share of runs that passed every check. A run that fails a hard check counts as a
     * failed run of its label too.
     */
    public synchronized List<LabelShare> shares(BenchEntry entry) {
        Map<String, int[]> counts = new LinkedHashMap<>();
        for (Row row : this.rows.getOrDefault(entry.id(), List.of())) {
            int[] count = counts.computeIfAbsent(row.result().run().source().label(), label -> new int[2]);
            count[0]++;
            if (row.result().passed()) {
                count[1]++;
            }
        }
        List<LabelShare> shares = new ArrayList<>();
        counts.forEach((label, count) -> shares.add(new LabelShare(label, count[0], count[1],
                entry.manifest().floors().get(label))));
        return shares;
    }

    /** Writes {@code registry.md}: the registry's agents, and its problems when it has any. */
    public void registry(AgentBenchRegistry registry) {
        StringBuilder out = new StringBuilder();
        out.append("# Agent bench registry\n\n");
        out.append("Suite ").append(this.suite.code()).append(", seed ").append(this.seed).append(", ")
                .append(LocalDate.now()).append(".\n\n");
        out.append("| Agent | Runner | Model | Skills | Tools | Targets | Cases | Variants | Runs on | Floors |\n");
        out.append("| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |\n");
        for (BenchEntry entry : registry.entries()) {
            out.append("| ").append(entry.id()).append(" | ").append(entry.runner().code()).append(" | ")
                    .append(entry.model()).append(" | ")
                    .append(join(entry.pack().skills().stream().map(skill -> skill.id().value()).toList())).append(" | ")
                    .append(join(entry.pack().tools().stream().map(tool -> tool.value()).toList())).append(" | ")
                    .append(join(entry.targets())).append(" | ").append(entry.cases().size()).append(" | ")
                    .append(entry.manifest().variants().stream().map(BenchManifest.Variant::rule)
                            .collect(Collectors.joining(", ")))
                    .append(" | ").append(entry.manifest().runsOn().stream().map(BenchManifest.Suite::code)
                            .collect(Collectors.joining(", ")))
                    .append(" | ").append(entry.manifest().floors().isEmpty() ? "none"
                            : entry.manifest().floors().entrySet().stream()
                                    .map(floor -> floor.getKey() + " " + floor.getValue())
                                    .collect(Collectors.joining(", ")))
                    .append(" |\n");
        }
        if (!registry.problems().isEmpty()) {
            out.append("\n## Problems\n\n");
            registry.problems().forEach(problem -> out.append("- ").append(problem).append('\n'));
        }
        write(this.root.resolve("registry.md"), out.toString());
    }

    /** Writes {@code entry}'s summary and its runs, and returns where the summary went. */
    public synchronized Path write(BenchEntry entry) {
        String name = this.suite.code() + "-" + entry.model().name().replaceAll("[^A-Za-z0-9.-]+", "-");
        Path folder = this.root.resolve(entry.id().value());
        StringBuilder lines = new StringBuilder();
        for (Row row : this.rows.getOrDefault(entry.id(), List.of())) {
            lines.append(JSON.writeValueAsString(line(entry, row))).append('\n');
        }
        write(folder.resolve(name + ".jsonl"), lines.toString());
        write(folder.resolve(name + ".md"), summary(entry));
        return folder.resolve(name + ".md");
    }

    /** Writes {@code <suite>-skips.md}: every agent this suite did not run, and why. */
    public synchronized void writeSkips() {
        StringBuilder out = new StringBuilder("# Agents the " + this.suite.code() + " suite skipped\n\n");
        if (this.skipped.isEmpty()) {
            out.append("None.\n");
        }
        this.skipped.forEach((agent, reason) -> out.append("- ").append(agent).append(": ").append(reason).append('\n'));
        write(this.root.resolve(this.suite.code() + "-skips.md"), out.toString());
    }

    private String summary(BenchEntry entry) {
        StringBuilder out = new StringBuilder();
        out.append("# ").append(entry.id()).append(" on ").append(entry.model()).append("\n\n");
        out.append("Suite ").append(this.suite.code()).append(", seed ").append(this.seed).append(", ")
                .append(LocalDate.now()).append(".\n\n");
        out.append("| Label | Runs | Passed | Share | Floor |\n| --- | --- | --- | --- | --- |\n");
        for (LabelShare share : shares(entry)) {
            out.append("| ").append(share.label()).append(" | ").append(share.runs()).append(" | ")
                    .append(share.passed()).append(" | ").append("%.2f".formatted(share.share())).append(" | ")
                    .append(share.floor() == null ? "reported" : share.floor() + (share.met() ? "" : " missed"))
                    .append(" |\n");
        }
        out.append("\n| Case | Label | Repeat | Result | Failed checks | Fact check |\n");
        out.append("| --- | --- | --- | --- | --- | --- |\n");
        for (Row row : this.rows.getOrDefault(entry.id(), List.of())) {
            CaseChecks.Result result = row.result();
            out.append("| ").append(result.run().source().id()).append(" | ").append(result.run().source().label())
                    .append(" | ").append(row.repeat()).append(" | ")
                    .append(result.passed() ? "pass" : result.hardPassed() ? "label miss" : "hard fail").append(" | ")
                    .append(result.failed().stream().map(check -> check.name() + ": " + cell(check.detail()))
                            .collect(Collectors.joining("<br>")))
                    .append(" | ").append(Optional.ofNullable(row.factCheck()).orElse("")).append(" |\n");
        }
        stability(entry).ifPresent(out::append);
        return out.toString();
    }

    /** With repeats, the cases whose runs did not all end alike. */
    private Optional<String> stability(BenchEntry entry) {
        Map<String, List<Row>> byCase = new LinkedHashMap<>();
        for (Row row : this.rows.getOrDefault(entry.id(), List.of())) {
            byCase.computeIfAbsent(row.result().run().source().id(), id -> new ArrayList<>()).add(row);
        }
        if (byCase.values().stream().allMatch(runs -> runs.size() < 2)) {
            return Optional.empty();
        }
        StringBuilder out = new StringBuilder("\n## Stability\n\n| Case | Runs | Passed | Same output |\n");
        out.append("| --- | --- | --- | --- |\n");
        byCase.forEach((id, runs) -> {
            long passed = runs.stream().filter(row -> row.result().passed()).count();
            long outputs = runs.stream().map(row -> row.result().run().output().toString()).distinct().count();
            out.append("| ").append(id).append(" | ").append(runs.size()).append(" | ").append(passed).append(" | ")
                    .append(outputs == 1 ? "yes" : "no, " + outputs + " outputs").append(" |\n");
        });
        return Optional.of(out.toString());
    }

    private ObjectNode line(BenchEntry entry, Row row) {
        CaseRun run = row.result().run();
        ObjectNode line = JSON.createObjectNode();
        line.put("agent", entry.id().value());
        line.put("suite", this.suite.code());
        line.put("model", entry.model().toString());
        line.put("seed", this.seed);
        line.put("case", run.source().id());
        line.put("label", run.source().label());
        line.put("variant", run.source().variant());
        line.put("repeat", row.repeat());
        line.put("passed", row.result().passed());
        line.put("hardPassed", row.result().hardPassed());
        line.put("elapsedMs", run.elapsed().toMillis());
        line.put("modelCalls", run.ownCalls().size());
        line.put("failure", run.failure() == null ? null : run.failure().reason() + ": " + run.failure().detail());
        line.put("error", run.error());
        line.put("factCheck", row.factCheck());
        ArrayNode checks = line.putArray("checks");
        for (CaseChecks.Check check : row.result().checks()) {
            checks.addObject().put("name", check.name()).put("kind", check.kind().name()).put("passed", check.passed())
                    .put("detail", check.detail());
        }
        line.set("output", run.output().isMissingNode() ? JSON.nullNode() : run.output());
        return line;
    }

    private static String join(List<String> values) {
        return values.isEmpty() ? "none" : String.join(", ", values);
    }

    private static String cell(String text) {
        return CaseChecks.clip(text.replace("|", "\\|").replace("\n", " "));
    }

    private static void write(Path path, String text) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, text, StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
