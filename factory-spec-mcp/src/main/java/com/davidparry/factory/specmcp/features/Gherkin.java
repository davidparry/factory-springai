package com.davidparry.factory.specmcp.features;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Predicate;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.Words;

import io.cucumber.gherkin.GherkinParser;
import io.cucumber.messages.types.Envelope;
import io.cucumber.messages.types.Feature;
import io.cucumber.messages.types.ParseError;
import io.cucumber.messages.types.Tag;

/**
 * Feature-file text as a {@link FeatureDoc}, through Cucumber's own parser. The parser drops comments, so
 * the header above the feature keyword and the closing comment block are read off the raw text. Scenarios
 * inside a {@code Rule:} and the {@code Background:} are not listed.
 */
public final class Gherkin {

    private Gherkin() {
    }

    /** {@code content} parsed; a refusal names the file {@code path}. */
    public static FeatureDoc parse(String path, String content) {
        return doc(path, content, feature(path, content));
    }

    /** The feature {@code content} declares, with the line everything in it starts on; a refusal names the file {@code path}. */
    static Feature feature(String path, String content) {
        List<Envelope> envelopes = GherkinParser.builder().includeSource(false).includePickles(false).build()
            .parse(path, content.getBytes(StandardCharsets.UTF_8)).toList();
        envelopes.stream().flatMap(envelope -> envelope.getParseError().stream()).map(ParseError::getMessage).findFirst()
            .ifPresent(error -> {
                throw invalid(path, error);
            });
        return envelopes.stream().flatMap(envelope -> envelope.getGherkinDocument().stream())
            .flatMap(document -> document.getFeature().stream()).findFirst()
            .orElseThrow(() -> invalid(path, "the file has no Feature"));
    }

    /** {@code feature}, parsed from {@code content}, as the file {@code path}. */
    static FeatureDoc doc(String path, String content, Feature feature) {
        List<ScenarioDoc> scenarios = feature.getChildren().stream()
            .flatMap(child -> child.getScenario().stream())
            .map(scenario -> new ScenarioDoc(scenario.getName(), tags(scenario.getTags()),
                    scenario.getSteps().stream().map(step -> Words.trim(step.getKeyword()) + " " + step.getText())
                        .toList()))
            .toList();
        List<String> lines = Words.lines(content);
        return new FeatureDoc(path, feature.getName(), tags(feature.getTags()),
                leadingComments(lines, feature.getLocation().getLine()), description(feature.getDescription()),
                scenarios, trailingComments(lines));
    }

    /** One step of a scenario as Cucumber runs it: an outline's rows expanded, the background's steps included. */
    public record PickleStep(String scenario, String text) {
    }

    /** Every step Cucumber would run for {@code content}, scenario by scenario; a refusal names the file {@code path}. */
    public static List<PickleStep> pickleSteps(String path, String content) {
        List<Envelope> envelopes = GherkinParser.builder().includeSource(false).includeGherkinDocument(false)
            .includePickles(true).build().parse(path, content.getBytes(StandardCharsets.UTF_8)).toList();
        envelopes.stream().flatMap(envelope -> envelope.getParseError().stream()).map(ParseError::getMessage).findFirst()
            .ifPresent(error -> {
                throw invalid(path, error);
            });
        return envelopes.stream().flatMap(envelope -> envelope.getPickle().stream())
            .flatMap(pickle -> pickle.getSteps().stream().map(step -> new PickleStep(pickle.getName(), step.getText())))
            .toList();
    }

    private static SpecException invalid(String path, String error) {
        return new SpecException(path + ": not valid Gherkin - " + error);
    }

    private static List<String> tags(List<Tag> tags) {
        return tags.stream().map(Tag::getName).toList();
    }

    private static List<String> description(String description) {
        return Words.lines(description).stream().map(Words::trim).filter(line -> !line.isEmpty()).toList();
    }

    /** The comment lines above the feature keyword, first to last, blank lines between them kept. */
    private static List<String> leadingComments(List<String> lines, int featureLine) {
        List<String> preamble = lines.subList(0, Math.min(lines.size(), featureLine - 1));
        int first = indexOf(preamble, Gherkin::isComment);
        if (first < 0) {
            return List.of();
        }
        int last = lastIndexOf(preamble, Gherkin::isComment);
        return preamble.subList(first, last + 1).stream().map(Words::trimTrailing).toList();
    }

    /**
     * The run of comment lines that closes the file: from the first comment after the last real content to
     * the last comment, blank lines between them kept. Real content always comes first, because the feature
     * line does, which keeps the header out of it.
     */
    private static List<String> trailingComments(List<String> lines) {
        int last = lastIndexOf(lines, Gherkin::isComment);
        if (last < 0 || !lines.subList(last + 1, lines.size()).stream().allMatch(Words::isBlank)) {
            return List.of();
        }
        int content = lastIndexOf(lines.subList(0, last), line -> !isComment(line) && !Words.isBlank(line));
        int first = content + 1 + indexOf(lines.subList(content + 1, last + 1), Gherkin::isComment);
        return lines.subList(first, last + 1).stream().map(Words::trimTrailing).toList();
    }

    private static boolean isComment(String line) {
        return Words.trimLeading(line).startsWith("#");
    }

    private static int indexOf(List<String> lines, Predicate<String> test) {
        for (int i = 0; i < lines.size(); i++) {
            if (test.test(lines.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static int lastIndexOf(List<String> lines, Predicate<String> test) {
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (test.test(lines.get(i))) {
                return i;
            }
        }
        return -1;
    }
}
