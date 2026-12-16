package com.davidparry.factory.adapter.human;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.PageValues;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

/**
 * A pack's Markdown page for a person's decision. It is rendered to HTML once, when the pack loads,
 * with raw HTML escaped and unsafe link addresses dropped, and filled with the board's values for
 * each request. Every value is escaped where it lands: standing alone in a paragraph, a list of
 * plain values becomes a list, a list of records of plain values becomes a table with a column for
 * each name the records use, and anything else nested becomes formatted JSON; inside text it stays
 * text.
 *
 * <p>A placeholder is {@code {{work}}}, {@code {{agent}}}, {@code {{step}}}, {@code {{reason}}},
 * {@code {{tries}}}, {@code {{output}}}, or {@code {{output/<path>}}} for one value of the output
 * by JSON Pointer. One the page does not know, or one inside a link or image address, is refused
 * when the pack loads.
 */
public final class MarkdownPage implements HumanPage.PageTemplate {

    static final Set<String> NAMES = Set.of("work", "agent", "step", "reason", "tries", "output");

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([^{}]*?)\\s*}}");

    private static final Pattern SENTINEL = Pattern.compile("(<p>)?\uE000(\\d+)\uE001(</p>)?");

    private static final Parser PARSER = Parser.builder().build();

    private static final HtmlRenderer RENDERER = HtmlRenderer.builder().escapeHtml(true).sanitizeUrls(true).build();

    private static final int MAX_VALUE = 64 * 1024;

    private static final String NONE = "(none)";

    private final String html;

    private final List<String> placeholders;

    private MarkdownPage(String html, List<String> placeholders) {
        this.html = html;
        this.placeholders = List.copyOf(placeholders);
    }

    /** {@code markdown} rendered and checked; refused with the placeholder at fault. */
    public static MarkdownPage compile(String markdown) {
        Objects.requireNonNull(markdown, "markdown");
        if (markdown.indexOf('\uE000') >= 0 || markdown.indexOf('\uE001') >= 0) {
            throw new IllegalArgumentException("A page cannot contain the characters U+E000 or U+E001");
        }
        Matcher matcher = PLACEHOLDER.matcher(markdown);
        StringBuilder marked = new StringBuilder();
        List<String> names = new ArrayList<>();
        while (matcher.find()) {
            String name = matcher.group(1);
            check(name);
            matcher.appendReplacement(marked, Matcher.quoteReplacement("\uE000" + names.size() + "\uE001"));
            names.add(name);
        }
        matcher.appendTail(marked);
        String html = RENDERER.render(PARSER.parse(marked.toString()));
        for (int i = 0; i < names.size(); i++) {
            int at = html.indexOf("\uE000" + i + "\uE001");
            if (at < 0 || html.lastIndexOf('<', at) > html.lastIndexOf('>', at)) {
                throw new IllegalArgumentException("{{" + names.get(i)
                        + "}} can stand only in the page's text, not in a link or image address");
            }
        }
        return new MarkdownPage(html, names);
    }

    @Override
    public String render(PageValues values) {
        Objects.requireNonNull(values, "values");
        JsonNode output = parse(values.output());
        Matcher matcher = SENTINEL.matcher(this.html);
        StringBuilder page = new StringBuilder();
        while (matcher.find()) {
            JsonNode value = value(this.placeholders.get(Integer.parseInt(matcher.group(2))), values, output);
            boolean alone = matcher.group(1) != null && matcher.group(3) != null;
            String html = alone ? block(value) : wrap(matcher.group(1), inline(value), matcher.group(3));
            matcher.appendReplacement(page, Matcher.quoteReplacement(html));
        }
        matcher.appendTail(page);
        return page.toString();
    }

    private static void check(String name) {
        if (NAMES.contains(name) || name.startsWith("output/") && name.length() > "output/".length()) {
            return;
        }
        throw new IllegalArgumentException("{{" + name + "}} is not a placeholder; use one of " + NAMES.stream()
                .sorted().map(known -> "{{" + known + "}}").toList() + " or {{output/<path>}}");
    }

    private static JsonNode value(String name, PageValues values, JsonNode output) {
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        return switch (name) {
            case "work" -> nodes.stringNode(values.work());
            case "agent" -> nodes.stringNode(values.agent());
            case "step" -> nodes.stringNode(values.step());
            case "reason" -> values.reason().isEmpty() ? nodes.missingNode() : nodes.stringNode(values.reason());
            case "tries" -> nodes.numberNode(values.tries());
            case "output" -> output;
            default -> output.at(name.substring("output".length()));
        };
    }

    private static JsonNode parse(String output) {
        if (output.isBlank()) {
            return JsonNodeFactory.instance.missingNode();
        }
        try {
            return JsonSchemas.JSON.readTree(output);
        }
        catch (JacksonException ex) {
            return JsonNodeFactory.instance.stringNode(output);
        }
    }

    private static String block(JsonNode value) {
        if (value.isArray() && !value.isEmpty() && scalars(value)) {
            StringBuilder list = new StringBuilder("<ul>\n");
            value.forEach(item -> list.append("<li>").append(escape(scalar(item))).append("</li>\n"));
            return list.append("</ul>").toString();
        }
        if (value.isArray() && records(value)) {
            return table(value);
        }
        if (value.isContainer() && !value.isEmpty()) {
            return "<pre><code class=\"language-json\">" + escape(JsonSchemas.JSON.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(value)) + "</code></pre>";
        }
        return "<p>" + lines(inlineText(value)) + "</p>";
    }

    private static String table(JsonNode records) {
        Set<String> columns = new LinkedHashSet<>();
        records.forEach(row -> row.properties().forEach(cell -> columns.add(cell.getKey())));
        StringBuilder table = new StringBuilder("<table>\n<thead>\n<tr>");
        columns.forEach(column -> table.append("<th>").append(escape(column)).append("</th>"));
        table.append("</tr>\n</thead>\n<tbody>\n");
        records.forEach(row -> {
            table.append("<tr>");
            columns.forEach(column -> table.append("<td>").append(lines(inlineText(row.path(column)))).append("</td>"));
            table.append("</tr>\n");
        });
        return table.append("</tbody>\n</table>").toString();
    }

    /** Whether every item of {@code array} is a record of plain values, and some record names one. */
    private static boolean records(JsonNode array) {
        boolean named = false;
        for (JsonNode item : array) {
            if (!item.isObject() || !scalars(item)) {
                return false;
            }
            named |= !item.isEmpty();
        }
        return named;
    }

    private static String lines(String text) {
        return escape(text).replace("\n", "<br />\n");
    }

    private static String inline(JsonNode value) {
        return escape(inlineText(value));
    }

    private static String inlineText(JsonNode value) {
        if (value.isMissingNode() || value.isNull() || value.isContainer() && value.isEmpty()) {
            return NONE;
        }
        if (value.isArray() && scalars(value)) {
            List<String> items = new ArrayList<>();
            value.forEach(item -> items.add(scalar(item)));
            return String.join(", ", items);
        }
        return value.isContainer() ? JsonSchemas.JSON.writeValueAsString(value) : scalar(value);
    }

    private static boolean scalars(JsonNode container) {
        for (JsonNode item : container.values()) {
            if (item.isContainer()) {
                return false;
            }
        }
        return true;
    }

    private static String scalar(JsonNode value) {
        return value.isNull() ? NONE : value.asString();
    }

    private static String wrap(String open, String html, String close) {
        return (open == null ? "" : open) + html + (close == null ? "" : close);
    }

    static String escape(String text) {
        String cut = text.length() > MAX_VALUE ? text.substring(0, MAX_VALUE) + " …" : text;
        StringBuilder escaped = new StringBuilder(cut.length() + 16);
        for (int i = 0; i < cut.length(); i++) {
            char c = cut.charAt(i);
            switch (c) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&#39;");
                default -> escaped.append(c);
            }
        }
        return escaped.toString();
    }
}
