package com.davidparry.factory.specmcp.project;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MavenEditTest {

    @Test
    void aDependencyGoesLastInItsListAndABomInADependencyManagementCreatedForIt() {
        MavenEdit edit = new MavenEdit("""
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <dependencies>
                    <dependency>
                      <groupId>a</groupId>
                      <artifactId>b</artifactId>
                    </dependency>
                  </dependencies>
                </project>
                """);
        edit.dependency("io.cucumber:cucumber-java", null, "test");
        edit.bom("io.cucumber:cucumber-bom", "7.0.0");

        assertThat(edit.text()).isEqualTo("""
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <dependencies>
                    <dependency>
                      <groupId>a</groupId>
                      <artifactId>b</artifactId>
                    </dependency>
                    <dependency>
                      <groupId>io.cucumber</groupId>
                      <artifactId>cucumber-java</artifactId>
                      <scope>test</scope>
                    </dependency>
                  </dependencies>
                  <dependencyManagement>
                    <dependencies>
                      <dependency>
                        <groupId>io.cucumber</groupId>
                        <artifactId>cucumber-bom</artifactId>
                        <version>7.0.0</version>
                        <type>pom</type>
                        <scope>import</scope>
                      </dependency>
                    </dependencies>
                  </dependencyManagement>
                </project>
                """);
        assertThat(Xml.parse(edit.text())).isPresent();
    }

    @Test
    void aSelfClosingListIsOpenedAndTabsAndCarriageReturnsAreKept() {
        MavenEdit edit = new MavenEdit("<project>\r\n\t<dependencies/>\r\n</project>\r\n");
        edit.dependency("g:a", "1.0", null);

        assertThat(edit.text()).isEqualTo("<project>\r\n\t<dependencies>\r\n\t\t<dependency>\r\n"
                + "\t\t\t<groupId>g</groupId>\r\n\t\t\t<artifactId>a</artifactId>\r\n\t\t\t<version>1.0</version>\r\n"
                + "\t\t</dependency>\r\n\t</dependencies>\r\n</project>\r\n");
    }

    @Test
    void aListClosedOnALineOfItsOwnContentGetsTheEntryAfterThatContent() {
        MavenEdit oneLine = new MavenEdit("<project><dependencies></dependencies></project>");
        oneLine.dependency("g:a", null, "test");
        assertThat(oneLine.text()).isEqualTo("<project><dependencies>\n    <dependency>\n        <groupId>g</groupId>\n"
                + "        <artifactId>a</artifactId>\n        <scope>test</scope>\n    </dependency>\n"
                + "</dependencies></project>");

        MavenEdit trailing = new MavenEdit("""
                <project>
                  <dependencies>
                    <dependency><groupId>a</groupId><artifactId>b</artifactId></dependency></dependencies>
                </project>
                """);
        trailing.dependency("g:a", null, null);
        assertThat(trailing.text()).isEqualTo("""
                <project>
                  <dependencies>
                    <dependency><groupId>a</groupId><artifactId>b</artifactId></dependency>
                    <dependency>
                      <groupId>g</groupId>
                      <artifactId>a</artifactId>
                    </dependency>
                  </dependencies>
                </project>
                """);
    }

    @Test
    void anEmptyProjectGetsTheDefaultIndentation() {
        MavenEdit edit = new MavenEdit("<project/>");
        edit.dependency("g:a", null, "test");

        assertThat(edit.text()).isEqualTo("<project>\n    <dependencies>\n        <dependency>\n"
                + "            <groupId>g</groupId>\n            <artifactId>a</artifactId>\n"
                + "            <scope>test</scope>\n        </dependency>\n    </dependencies>\n</project>");
    }
}
