package com.davidparry.factory.specmcp.project;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class XmlOutlineTest {

    @Test
    void elementsAreFoundByPathPastCommentsCdataInstructionsTheDoctypeAndQuotedBrackets() {
        String xml = """
                <?xml version="1.0"?>
                <!DOCTYPE project>
                <project a="x>y" b='p>q'>
                  <!-- <dependencies> in a comment -->
                  <name><![CDATA[<not-a-tag>]]></name>
                  <dependencies/>
                  <build>
                    <plugins></plugins>
                  </build>
                </project>
                """;
        XmlOutline outline = XmlOutline.of(xml);

        XmlOutline.Element dependencies = outline.find("project/dependencies").orElseThrow();
        assertThat(dependencies.name()).isEqualTo("dependencies");
        assertThat(dependencies.selfClosing()).isTrue();
        assertThat(xml.substring(dependencies.start(), dependencies.end())).isEqualTo("<dependencies/>");
        XmlOutline.Element plugins = outline.find("project/build/plugins").orElseThrow();
        assertThat(plugins.selfClosing()).isFalse();
        assertThat(xml.substring(plugins.start(), plugins.open())).isEqualTo("<plugins>");
        assertThat(xml.substring(plugins.close(), plugins.end())).isEqualTo("</plugins>");
        assertThat(outline.children("project")).extracting(XmlOutline.Element::name)
            .containsExactly("name", "dependencies", "build");
        assertThat(outline.find("project/missing")).isEmpty();
    }
}
