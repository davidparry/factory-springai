package com.davidparry.factory.specmcp.catalog;

import java.util.List;
import java.util.Map;

/**
 * JSON in the layout every catalog file and tool reply has always had: two spaces a level, one member
 * or element a line, {@code "key": value}, {@code []} and {@code {}} for empty containers, and only a
 * quote, a backslash and control characters escaped. A file written in another layout would show every
 * line as changed in the checkout's diff.
 */
public final class JsonText {

    private static final String HEX = "0123456789abcdef";

    private JsonText() {
    }

    /**
     * {@code value} as indented JSON. A value is a {@link Map} of string keys, a {@link List}, a
     * {@link String}, a {@link Boolean}, a {@link Long} or an {@link Integer}, or null.
     */
    public static String pretty(Object value) {
        StringBuilder out = new StringBuilder();
        write(out, value, 0);
        return out.toString();
    }

    private static void write(StringBuilder out, Object value, int depth) {
        switch (value) {
            case null -> out.append("null");
            case String text -> string(out, text);
            case Boolean flag -> out.append(flag);
            case Long number -> out.append(number);
            case Integer number -> out.append(number);
            case Map<?, ?> members -> object(out, members, depth);
            case List<?> elements -> array(out, elements, depth);
            default -> throw new IllegalArgumentException("JSON has no " + value.getClass().getSimpleName());
        }
    }

    private static void object(StringBuilder out, Map<?, ?> members, int depth) {
        if (members.isEmpty()) {
            out.append("{}");
            return;
        }
        out.append("{\n");
        int index = 0;
        for (Map.Entry<?, ?> member : members.entrySet()) {
            indent(out, depth + 1);
            string(out, (String) member.getKey());
            out.append(": ");
            write(out, member.getValue(), depth + 1);
            out.append(++index < members.size() ? ",\n" : "\n");
        }
        indent(out, depth);
        out.append('}');
    }

    private static void array(StringBuilder out, List<?> elements, int depth) {
        if (elements.isEmpty()) {
            out.append("[]");
            return;
        }
        out.append("[\n");
        for (int i = 0; i < elements.size(); i++) {
            indent(out, depth + 1);
            write(out, elements.get(i), depth + 1);
            out.append(i + 1 < elements.size() ? ",\n" : "\n");
        }
        indent(out, depth);
        out.append(']');
    }

    private static void indent(StringBuilder out, int depth) {
        out.append("  ".repeat(depth));
    }

    private static void string(StringBuilder out, String text) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append("\\u00").append(HEX.charAt(c >> 4)).append(HEX.charAt(c & 0xF));
                    }
                    else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }
}
