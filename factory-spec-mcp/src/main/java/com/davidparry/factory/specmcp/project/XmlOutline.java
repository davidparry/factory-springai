package com.davidparry.factory.specmcp.project;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Where each element of a well-formed XML text starts and ends, so an edit can insert into the text and
 * leave every other character, comments and formatting included, as it was. Comments, CDATA, processing
 * instructions and the doctype are skipped; a quoted attribute value may hold a {@code >}.
 */
final class XmlOutline {

    /**
     * One element: its path of tag names from the document element, the offset of its start tag, the offset
     * just past that tag, the offset of its end tag, and the offset just past the element. A self-closing
     * element's start tag is also its end.
     */
    record Element(String path, int start, int open, int close, int end) {

        String name() {
            return this.path.substring(this.path.lastIndexOf('/') + 1);
        }

        boolean selfClosing() {
            return this.open == this.end;
        }
    }

    private record Open(String path, int start, int open) {
    }

    private final List<Element> elements;

    private XmlOutline(List<Element> elements) {
        this.elements = elements;
    }

    /** The outline of {@code text}, which must be well-formed. */
    static XmlOutline of(String text) {
        List<Element> found = new ArrayList<>();
        Deque<Open> open = new ArrayDeque<>();
        int at = text.indexOf('<');
        while (at >= 0) {
            int next;
            if (text.startsWith("<!--", at)) {
                next = text.indexOf("-->", at) + 3;
            }
            else if (text.startsWith("<![CDATA[", at)) {
                next = text.indexOf("]]>", at) + 3;
            }
            else if (text.startsWith("<?", at)) {
                next = text.indexOf("?>", at) + 2;
            }
            else if (text.startsWith("<!", at)) {
                next = text.indexOf('>', at) + 1;
            }
            else if (text.startsWith("</", at)) {
                next = text.indexOf('>', at) + 1;
                Open element = open.pop();
                found.add(new Element(element.path(), element.start(), element.open(), at, next));
            }
            else {
                next = tagEnd(text, at);
                String name = name(text, at + 1);
                String path = open.isEmpty() ? name : open.peek().path() + "/" + name;
                if (text.charAt(next - 2) == '/') {
                    found.add(new Element(path, at, next, next, next));
                }
                else {
                    open.push(new Open(path, at, next));
                }
            }
            at = text.indexOf('<', next);
        }
        return new XmlOutline(found);
    }

    /** The first element at {@code path}. */
    Optional<Element> find(String path) {
        return this.elements.stream().filter(element -> element.path().equals(path)).findFirst();
    }

    /** The children of the element at {@code path}, in document order. */
    List<Element> children(String path) {
        return this.elements.stream().filter(element -> element.path().startsWith(path + "/")
                && element.path().indexOf('/', path.length() + 1) < 0)
            .sorted((a, b) -> Integer.compare(a.start(), b.start())).toList();
    }

    private static int tagEnd(String text, int from) {
        char quote = 0;
        int at = from;
        while (true) {
            char c = text.charAt(at++);
            if (quote != 0) {
                quote = c == quote ? 0 : quote;
            }
            else if (c == '"' || c == '\'') {
                quote = c;
            }
            else if (c == '>') {
                return at;
            }
        }
    }

    private static String name(String text, int from) {
        int at = from;
        while (!Character.isWhitespace(text.charAt(at)) && text.charAt(at) != '/' && text.charAt(at) != '>') {
            at++;
        }
        return text.substring(from, at);
    }
}
