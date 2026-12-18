package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * How each checkout the run opened builds and tests, as the spec server's {@code project_inspect}
 * read it: its fingerprint, and each buildable unit with its ecosystem, build, code, test frameworks,
 * layout, gaps and the recipes that close them. The run records the facts on the board before the
 * setup step, and again after a setup changed a build; the newest entry wins. Every path is relative
 * to the checkout's root.
 */
public record ProjectFacts(List<Checkout> checkouts) {

    /** How many production or test types {@link #text()} names per unit. */
    private static final int TYPES_SHOWN = 20;

    public ProjectFacts {
        checkouts = checkouts == null ? List.of() : List.copyOf(checkouts);
    }

    /** No checkout: a run that named no repository, or whose checkouts were not opened. */
    public static ProjectFacts none() {
        return new ProjectFacts(List.of());
    }

    /** The newest facts the run recorded on {@code board}, or {@link #none()}. */
    public static ProjectFacts newest(BoardView board) {
        return board.latest(MemoryId.PROJECT, ProjectFacts.class).orElseGet(ProjectFacts::none);
    }

    /** Every unit the factory sets up tests for and runs them in: a Java unit of a Maven or Gradle build. */
    public List<Target> testable() {
        List<Target> found = new ArrayList<>();
        for (Checkout checkout : this.checkouts) {
            checkout.units().stream().filter(Unit::testable).forEach(unit -> found.add(new Target(checkout.repository(),
                    unit)));
        }
        return List.copyOf(found);
    }

    /** The testable units that still have a gap, which the setup step has to close. */
    public List<Target> gaps() {
        return testable().stream().filter(target -> !target.unit().gaps().isEmpty()).toList();
    }

    /**
     * The unit {@code unit} of the checkout named {@code repository}. A blank repository names the
     * only checkout when there is one.
     */
    public Optional<Target> target(String repository, String unit) {
        String named = repository == null ? "" : repository.strip();
        List<Checkout> candidates = named.isEmpty() && this.checkouts.size() == 1 ? this.checkouts
                : this.checkouts.stream().filter(checkout -> checkout.repository().equals(named)).toList();
        for (Checkout checkout : candidates) {
            for (Unit found : checkout.units()) {
                if (found.id().equals(unit == null ? "" : unit.strip())) {
                    return Optional.of(new Target(checkout.repository(), found));
                }
            }
        }
        return Optional.empty();
    }

    /** The facts as the testing agents read them. */
    public String text() {
        if (this.checkouts.isEmpty()) {
            return "Project facts: no checkout was inspected.\n";
        }
        StringBuilder text = new StringBuilder();
        for (Checkout checkout : this.checkouts) {
            text.append("Checkout ").append(checkout.repository());
            if (!checkout.url().isEmpty()) {
                text.append(" (").append(checkout.url()).append(')');
            }
            text.append('\n');
            if (!checkout.note().isEmpty()) {
                text.append("  ").append(checkout.note()).append('\n');
            }
            for (Unit unit : checkout.units()) {
                unit.describe(text);
            }
        }
        return text.toString();
    }

    /** One checkout: its repository's name and URL, its source fingerprint, its units, and what the inspector noted. */
    public record Checkout(String repository, String url, String fingerprint, List<Unit> units, String note) {

        public Checkout {
            repository = repository == null ? "" : repository;
            url = url == null ? "" : url;
            fingerprint = fingerprint == null ? "" : fingerprint;
            units = units == null ? List.of() : List.copyOf(units);
            note = note == null ? "" : note;
        }
    }

    /**
     * One buildable unit, a Maven module or a Gradle project: its id, ecosystem and languages, its
     * build, its base package, the first of its production and test types, its frameworks, its
     * layout, what it lacks for tests, the recipes offered to close that, and whether the factory
     * tests it.
     */
    public record Unit(String id, String ecosystem, List<String> languages, Build build, String basePackage,
            List<String> productionTypes, List<String> testTypes, List<Framework> frameworks, Layout layout,
            List<String> gaps, List<String> recipes, boolean testable) {

        public Unit {
            id = id == null ? "" : id;
            ecosystem = ecosystem == null ? "" : ecosystem;
            languages = languages == null ? List.of() : List.copyOf(languages);
            build = build == null ? new Build("", "", false, List.of()) : build;
            basePackage = basePackage == null ? "" : basePackage;
            productionTypes = productionTypes == null ? List.of() : List.copyOf(productionTypes);
            testTypes = testTypes == null ? List.of() : List.copyOf(testTypes);
            frameworks = frameworks == null ? List.of() : List.copyOf(frameworks);
            layout = layout == null ? new Layout(List.of(), List.of(), List.of(), "", "") : layout;
            gaps = gaps == null ? List.of() : List.copyOf(gaps);
            recipes = recipes == null ? List.of() : List.copyOf(recipes);
        }

        private void describe(StringBuilder text) {
            text.append("  Unit ").append(this.id).append(": ").append(this.ecosystem);
            if (!this.languages.isEmpty()) {
                text.append(", ").append(String.join(", ", this.languages));
            }
            text.append(this.testable ? "" : " (the factory does not set up tests here)").append('\n');
            text.append("    Build: ").append(this.build.file()).append(", run with ").append(this.build.launcher())
                .append(this.build.runnable() ? "" : "; this host cannot run it: " + String.join("; ",
                        this.build.missing()))
                .append('\n');
            text.append("    Base package: ").append(this.basePackage.isEmpty() ? "none yet" : this.basePackage)
                .append('\n');
            for (Framework framework : this.frameworks) {
                text.append("    ").append(framework.kind()).append(" framework ").append(framework.id())
                    .append(framework.wired() ? ", wired" : ", not wired");
                if (!framework.evidence().isEmpty()) {
                    text.append(": ").append(String.join("; ", framework.evidence()));
                }
                text.append('\n');
            }
            text.append("    Production code: ").append(String.join(", ", this.layout.production())).append('\n');
            text.append("    Tests: ").append(String.join(", ", this.layout.tests())).append('\n');
            text.append("    Features: ").append(this.layout.features()).append(", glue: ")
                .append(this.layout.glue().isEmpty() ? "none yet" : this.layout.glue()).append('\n');
            text.append("    Production types: ").append(shown(this.productionTypes)).append('\n');
            text.append("    Test types: ").append(shown(this.testTypes)).append('\n');
            text.append("    Gaps: ").append(this.gaps.isEmpty() ? "none" : String.join(", ", this.gaps));
            text.append("; recipes: ").append(this.recipes.isEmpty() ? "none" : String.join(", ", this.recipes))
                .append('\n');
        }

        private static String shown(List<String> types) {
            if (types.isEmpty()) {
                return "none";
            }
            List<String> first = types.subList(0, Math.min(TYPES_SHOWN, types.size()));
            return String.join(", ", first) + (types.size() > first.size() ? " and more" : "");
        }
    }

    /** How a unit builds: its build file, the wrapper or tool that runs it, and what this host lacks to run it. */
    public record Build(String file, String launcher, boolean runnable, List<String> missing) {

        public Build {
            file = file == null ? "" : file;
            launcher = launcher == null ? "" : launcher;
            missing = missing == null ? List.of() : List.copyOf(missing);
        }
    }

    /** A framework the unit declares, of kind {@code unit}, {@code bdd} or {@code platform}, and whether its build runs it. */
    public record Framework(String id, String kind, boolean wired, List<String> evidence) {

        public Framework {
            id = id == null ? "" : id;
            kind = kind == null ? "" : kind;
            evidence = evidence == null ? List.of() : List.copyOf(evidence);
        }
    }

    /** Where a unit's production code, tests, test resources and features are, and its step definitions' package. */
    public record Layout(List<String> production, List<String> tests, List<String> testResources, String features,
            String glue) {

        public Layout {
            production = production == null ? List.of() : List.copyOf(production);
            tests = tests == null ? List.of() : List.copyOf(tests);
            testResources = testResources == null ? List.of() : List.copyOf(testResources);
            features = features == null ? "" : features;
            glue = glue == null ? "" : glue;
        }
    }

    /** A unit with the name of the checkout it is in. */
    public record Target(String repository, Unit unit) {
    }
}
