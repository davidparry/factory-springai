package com.davidparry.factory.specmcp.project;

import java.util.Optional;

/**
 * Dependencies, platforms and the JUnit Platform added to a Gradle build script by inserting text, in the
 * script's own DSL: a dependency goes in as the last line of the top-level {@code dependencies} block, which
 * is created when the script has none, and the test task is told to use the JUnit Platform unless the
 * script already says so. Strings and comments are skipped when the blocks are found, and nothing already in
 * the script moves or changes.
 */
final class GradleEdit {

    private static final String INDENT = "    ";

    private static final String DEPENDENCIES = "dependencies";

    private String text;

    private final boolean kotlin;

    private final String newline;

    /** An edit of {@code text}, a Kotlin DSL script when {@code kotlin}, else a Groovy one. */
    GradleEdit(String text, boolean kotlin) {
        this.text = text;
        this.kotlin = kotlin;
        this.newline = text.contains("\r\n") ? "\r\n" : "\n";
    }

    /** The script as edited so far. */
    String text() {
        return this.text;
    }

    /** Add {@code coordinate}, its version left to a platform, to {@code configuration}. */
    void dependency(String configuration, String coordinate) {
        add(this.kotlin ? configuration + "(\"" + coordinate + "\")" : configuration + " '" + coordinate + "'");
    }

    /** Add the platform {@code coordinate} at {@code version} to the test classpath. */
    void platform(String coordinate, String version) {
        String notation = coordinate + ":" + version;
        add(this.kotlin ? "testImplementation(platform(\"" + notation + "\"))"
                : "testImplementation platform('" + notation + "')");
    }

    /** Tell the test task to use the JUnit Platform; false when the script already does. */
    boolean junitPlatform() {
        if (this.text.contains("useJUnitPlatform")) {
            return false;
        }
        append((this.kotlin ? "tasks.named<Test>(\"test\") {" : "tasks.named('test') {") + this.newline + INDENT
                + "useJUnitPlatform()" + this.newline + "}");
        return true;
    }

    private void add(String line) {
        Optional<int[]> block = block();
        if (block.isEmpty()) {
            append(DEPENDENCIES + " {" + this.newline + INDENT + line + this.newline + "}");
            return;
        }
        int open = block.get()[0];
        int close = block.get()[1];
        int openLine = this.text.lastIndexOf('\n', open) + 1;
        String indent = leading(this.text.substring(openLine)) + INDENT;
        int closeLine = this.text.lastIndexOf('\n', close) + 1;
        if (closeLine > open && this.text.substring(closeLine, close).isBlank()) {
            splice(closeLine, indent + line + this.newline);
        }
        else {
            splice(close, this.newline + indent + line + this.newline + leading(this.text.substring(openLine)));
        }
    }

    /** The offsets of the braces that open and close the top-level dependencies block. */
    private Optional<int[]> block() {
        int depth = 0;
        int open = -1;
        int at = 0;
        while (at < this.text.length()) {
            char c = this.text.charAt(at);
            if (this.text.startsWith("//", at)) {
                at = end(this.text.indexOf('\n', at));
            }
            else if (this.text.startsWith("/*", at)) {
                at = end(this.text.indexOf("*/", at + 2)) + 2;
            }
            else if (c == '"' || c == '\'') {
                at = closingQuote(at) + 1;
            }
            else {
                if (c == '{') {
                    open = depth == 0 && opensDependencies(at) ? at : open;
                    depth++;
                }
                else if (c == '}') {
                    depth--;
                    if (depth == 0 && open >= 0) {
                        return Optional.of(new int[] { open, at });
                    }
                }
                at++;
            }
        }
        return Optional.empty();
    }

    private int end(int found) {
        return found < 0 ? this.text.length() : found;
    }

    private int closingQuote(int from) {
        char quote = this.text.charAt(from);
        int at = from + 1;
        while (at < this.text.length() && this.text.charAt(at) != quote && this.text.charAt(at) != '\n') {
            at += this.text.charAt(at) == '\\' ? 2 : 1;
        }
        return Math.min(at, this.text.length());
    }

    private boolean opensDependencies(int brace) {
        String before = this.text.substring(0, brace).stripTrailing();
        int start = before.length() - DEPENDENCIES.length();
        return before.endsWith(DEPENDENCIES) && (start == 0 || !Character.isJavaIdentifierPart(before.charAt(start - 1)));
    }

    private void append(String block) {
        String separator = this.text.isEmpty() || this.text.endsWith("\n") ? "" : this.newline;
        this.text = this.text + separator + (this.text.isEmpty() ? "" : this.newline) + block + this.newline;
    }

    private void splice(int at, String insert) {
        this.text = this.text.substring(0, at) + insert + this.text.substring(at);
    }

    private static String leading(String line) {
        return line.substring(0, line.length() - line.stripLeading().length());
    }
}
