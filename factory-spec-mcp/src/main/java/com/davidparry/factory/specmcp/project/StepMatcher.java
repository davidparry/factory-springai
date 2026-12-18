package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.features.Gherkin.PickleStep;
import com.davidparry.factory.specmcp.features.ProjectFeatures;
import com.davidparry.factory.specmcp.project.Signatures.Framework;

import io.cucumber.cucumberexpressions.Expression;
import io.cucumber.cucumberexpressions.ExpressionFactory;
import io.cucumber.cucumberexpressions.ParameterType;
import io.cucumber.cucumberexpressions.ParameterTypeRegistry;

/**
 * Which steps of a unit's feature files no step definition matches, judged the way Cucumber JVM judges
 * them: each annotated step definition in the unit's test sources is a Cucumber expression or a regular
 * expression, and a custom {@code @ParameterType} is registered before any expression is read.
 */
public final class StepMatcher {

    private static final String ESCAPES = "ntrbf";

    private static final String ESCAPED = "\n\t\r\b\f";

    private final ProjectTree tree;

    private final ProjectFeatures features;

    /** The matcher for the project at {@code root}, a real path, reading the feature files {@code features}. */
    public StepMatcher(Path root, ProjectFeatures features) {
        this(new ProjectTree(root, ProjectTree.Limits.DEFAULT), features);
    }

    StepMatcher(ProjectTree tree, ProjectFeatures features) {
        this.tree = tree;
        this.features = features;
    }

    /** The steps of {@code unit}'s feature files, or of {@code only} when it names any, that no definition matches. */
    public Map<String, Object> find(Unit unit, List<String> only) {
        Framework framework = unit.ecosystem().frameworks().stream().filter(candidate -> candidate.steps() != null)
            .findFirst()
            .orElseThrow(() -> new SpecException("Step definitions are matched for Cucumber JVM units; unit "
                    + unit.id() + " is " + unit.ecosystem().id() + "."));
        Pattern steps = Pattern.compile(framework.steps());
        Optional<Pattern> types = Optional.ofNullable(framework.parameterTypes()).map(Pattern::compile);
        ParameterTypeRegistry registry = new ParameterTypeRegistry(Locale.ENGLISH);
        List<String> unreadable = new ArrayList<>();
        List<String> definitions = new ArrayList<>();
        for (String source : unit.paths().tests().stream()
            .flatMap(root -> this.tree.sources(root, unit.ecosystem().extensions().keySet()).stream()).toList()) {
            String text = this.tree.read(source).orElse("");
            types.map(pattern -> pattern.matcher(text)).ifPresent(type -> {
                while (type.find()) {
                    define(registry, unescape(type.group(1)), type.group(2), source, unreadable);
                }
            });
            Matcher step = steps.matcher(text);
            while (step.find()) {
                definitions.add(unescape(step.group(1)));
            }
        }
        ExpressionFactory factory = new ExpressionFactory(registry);
        List<Expression> expressions = new ArrayList<>();
        for (String definition : definitions) {
            try {
                expressions.add(factory.createExpression(definition));
            }
            catch (RuntimeException ex) {
                unreadable.add("step definition \"" + definition + "\": " + ex.getMessage());
            }
        }
        List<Map<String, Object>> missing = new ArrayList<>();
        int checked = 0;
        for (String path : this.features.paths()) {
            if (inside(unit, path) && (only.isEmpty() || only.contains(path))) {
                try {
                    for (PickleStep step : this.features.pickleSteps(path)) {
                        checked++;
                        if (expressions.stream().noneMatch(expression -> expression.match(step.text()).isPresent())) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("feature", path);
                            row.put("scenario", step.scenario());
                            row.put("step", step.text());
                            missing.add(row);
                        }
                    }
                }
                catch (SpecException ex) {
                    unreadable.add(ex.getMessage());
                }
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("language", unit.code().languages().stream().findFirst().orElse("java"));
        body.put("framework", framework.id());
        body.put("definitions", definitions.size());
        body.put("steps", checked);
        body.put("missing", missing);
        body.put("unreadable", unreadable);
        body.put("nextStep", missing.isEmpty() && unreadable.isEmpty() ? "Every step has a step definition."
                : "Write a step definition in the glue package for each missing step, fix what is unreadable, then "
                        + "call step_definitions_find again.");
        return body;
    }

    /** The text of a Java string literal's body, its escapes read. */
    static String unescape(String literal) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < literal.length(); i++) {
            char c = literal.charAt(i);
            if (c == '\\' && i + 1 < literal.length()) {
                char next = literal.charAt(++i);
                int escape = ESCAPES.indexOf(next);
                text.append(escape < 0 ? next : ESCAPED.charAt(escape));
            }
            else {
                text.append(c);
            }
        }
        return text.toString();
    }

    private static void define(ParameterTypeRegistry registry, String regexp, String name, String source,
            List<String> unreadable) {
        try {
            registry.defineParameterType(new ParameterType<>(name, regexp, String.class, String::toString));
        }
        catch (RuntimeException ex) {
            unreadable.add("parameter type " + name + " in " + source + ": " + ex.getMessage());
        }
    }

    private static boolean inside(Unit unit, String path) {
        return ".".equals(unit.dir()) || path.startsWith(unit.dir() + "/");
    }
}
