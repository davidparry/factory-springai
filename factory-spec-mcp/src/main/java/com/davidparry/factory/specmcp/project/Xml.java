package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * XML a project holds, such as a POM or a JUnit report, read without a DTD or an external entity, so a file
 * from the client's repository cannot reach outside it. Elements are found by name, namespaces ignored.
 */
public final class Xml {

    private Xml() {
    }

    /** The root element of {@code text}, empty when it is not well-formed XML. */
    public static Optional<Element> parse(String text) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            return Optional.of(builder.parse(new InputSource(new StringReader(text))).getDocumentElement());
        }
        catch (ParserConfigurationException | SAXException | IOException ex) {
            return Optional.empty();
        }
    }

    /** The child elements of {@code parent}, in document order. */
    public static List<Element> elements(Element parent) {
        List<Element> children = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element element) {
                children.add(element);
            }
        }
        return children;
    }

    /** The child elements of {@code parent} named {@code name}, in document order. */
    public static List<Element> children(Element parent, String name) {
        return elements(parent).stream().filter(element -> element.getTagName().equals(name)).toList();
    }

    /** The first child element of {@code parent} named {@code name}. */
    public static Optional<Element> child(Element parent, String name) {
        return children(parent, name).stream().findFirst();
    }

    /** The trimmed text of the child {@code name} of {@code parent}, or null when there is none. */
    public static String text(Element parent, String name) {
        return child(parent, name).map(Node::getTextContent).map(String::strip).orElse(null);
    }

    /** The child elements of the element at {@code path} under {@code parent}, such as {@code dependencies/dependency}. */
    public static List<Element> at(Element parent, String path) {
        List<Element> level = List.of(parent);
        for (String name : path.split("/")) {
            level = level.stream().flatMap(element -> children(element, name).stream()).toList();
        }
        return level;
    }
}
