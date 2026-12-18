package com.davidparry.factory.specmcp.project;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GradleEditTest {

    @Test
    void aKotlinScriptGetsItsEntriesLastInTheTopLevelBlockPastBracesInCommentsAndStrings() {
        GradleEdit edit = new GradleEdit("""
                plugins {
                    java
                }

                dependencies {
                    implementation("org.example:lib:1.0") // a { in a comment
                    /* } */
                    testImplementation("org.example:quoted:{}")
                    constraints {
                    }
                }
                """, true);
        edit.dependency("testImplementation", "io.cucumber:cucumber-java");
        edit.platform("io.cucumber:cucumber-bom", "7.0.0");

        assertThat(edit.junitPlatform()).isTrue();
        assertThat(edit.junitPlatform()).isFalse();
        assertThat(edit.text()).isEqualTo("""
                plugins {
                    java
                }

                dependencies {
                    implementation("org.example:lib:1.0") // a { in a comment
                    /* } */
                    testImplementation("org.example:quoted:{}")
                    constraints {
                    }
                    testImplementation("io.cucumber:cucumber-java")
                    testImplementation(platform("io.cucumber:cucumber-bom:7.0.0"))
                }

                tasks.named<Test>("test") {
                    useJUnitPlatform()
                }
                """);
    }

    @Test
    void aGroovyScriptWithoutATopLevelBlockGetsOneAtTheEnd() {
        GradleEdit edit = new GradleEdit("buildscript {\n    dependencies { classpath 'x:y:1' }\n}\n"
                + "def name = 'it\\'s {'\napply plugin: 'java'", false);
        edit.dependency("testImplementation", "io.cucumber:cucumber-java");
        edit.platform("io.cucumber:cucumber-bom", "7.0.0");
        edit.junitPlatform();

        assertThat(edit.text()).isEqualTo("buildscript {\n    dependencies { classpath 'x:y:1' }\n}\n"
                + "def name = 'it\\'s {'\napply plugin: 'java'\n\ndependencies {\n"
                + "    testImplementation 'io.cucumber:cucumber-java'\n"
                + "    testImplementation platform('io.cucumber:cucumber-bom:7.0.0')\n}\n\n"
                + "tasks.named('test') {\n    useJUnitPlatform()\n}\n");
    }

    @Test
    void anEmptyScriptStartsWithTheBlockAndTheBlockAtTheStartIsFound() {
        GradleEdit edit = new GradleEdit("", false);
        edit.dependency("testImplementation", "g:a");
        edit.dependency("testRuntimeOnly", "g:b");

        assertThat(edit.text()).isEqualTo("dependencies {\n    testImplementation 'g:a'\n    testRuntimeOnly 'g:b'\n}\n");
    }

    @Test
    void aBlockClosedAfterContentOnItsLineGetsTheEntryOnALineOfItsOwn() {
        GradleEdit oneLine = new GradleEdit("testdependencies {\r\n}\r\n\tdependencies { implementation 'a:b' }\r\n",
                false);
        oneLine.dependency("testImplementation", "g:a");
        assertThat(oneLine.text()).isEqualTo("testdependencies {\r\n}\r\n\tdependencies { implementation 'a:b' \r\n"
                + "\t    testImplementation 'g:a'\r\n\t}\r\n");

        GradleEdit trailing = new GradleEdit("dependencies {\n    implementation 'a:b' }\n", false);
        trailing.dependency("testImplementation", "g:a");
        assertThat(trailing.text())
            .isEqualTo("dependencies {\n    implementation 'a:b' \n    testImplementation 'g:a'\n}\n");
    }

    @Test
    void anIndentedBlockGetsItsEntriesOneLevelDeeperThanItsOpeningLine() {
        GradleEdit edit = new GradleEdit("  dependencies {\n  }\n", false);
        edit.dependency("testImplementation", "g:a");

        assertThat(edit.text()).isEqualTo("  dependencies {\n      testImplementation 'g:a'\n  }\n");
    }

    @Test
    void aScriptEndingInACommentOrAnOpenStringHasNoBlockToFind() {
        GradleEdit comment = new GradleEdit("plugins { }\n// no dependencies", false);
        comment.dependency("testImplementation", "g:a");
        assertThat(comment.text()).endsWith("// no dependencies\n\ndependencies {\n    testImplementation 'g:a'\n}\n");

        GradleEdit block = new GradleEdit("plugins { }\n/* open", false);
        block.dependency("testImplementation", "g:a");
        assertThat(block.text()).startsWith("plugins { }\n/* open\n\ndependencies {");

        GradleEdit line = new GradleEdit("x = 'open\ndependencies {\n}\n", false);
        line.dependency("testImplementation", "g:a");
        assertThat(line.text()).isEqualTo("x = 'open\ndependencies {\n    testImplementation 'g:a'\n}\n");

        GradleEdit string = new GradleEdit("y = \"open", false);
        string.dependency("testImplementation", "g:a");
        assertThat(string.text()).isEqualTo("y = \"open\n\ndependencies {\n    testImplementation 'g:a'\n}\n");
    }
}
