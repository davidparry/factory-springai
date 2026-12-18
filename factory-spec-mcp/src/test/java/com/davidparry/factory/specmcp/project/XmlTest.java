package com.davidparry.factory.specmcp.project;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import static org.assertj.core.api.Assertions.assertThat;

class XmlTest {

    @Test
    void elementsAreFoundByNameAtAnyPath() {
        Element root = Xml.parse("<a><b> one </b><!-- c --><b>two</b><c><d>x</d><d>y</d></c>text</a>").orElseThrow();
        assertThat(Xml.elements(root)).extracting(Element::getTagName).containsExactly("b", "b", "c");
        assertThat(Xml.children(root, "b")).hasSize(2);
        assertThat(Xml.text(root, "b")).isEqualTo("one");
        assertThat(Xml.text(root, "missing")).isNull();
        assertThat(Xml.child(root, "c")).isPresent();
        assertThat(Xml.at(root, "c/d")).extracting(Element::getTextContent).containsExactly("x", "y");
        assertThat(Xml.at(root, "missing/d")).isEmpty();
    }

    @Test
    void textThatIsNotWellFormedOrCarriesADoctypeIsNotRead() {
        assertThat(Xml.parse("<a>")).isEmpty();
        assertThat(Xml.parse("")).isEmpty();
        assertThat(Xml.parse("<!DOCTYPE a><a/>")).isEmpty();
    }
}
