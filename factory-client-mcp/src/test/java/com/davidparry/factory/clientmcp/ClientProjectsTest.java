package com.davidparry.factory.clientmcp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientProjectsTest {

    @Test
    void aPrefixKeepsEveryProjectAndARepeatedUrlOnce() throws IOException {
        ClientProjects projects = load("""
                # a comment

                CL:petstore https://github.com/davidparry/petstore-factory
                CL:billing https://github.com/davidparry/billing
                CL:petstore https://github.com/davidparry/petstore-factory
                DP:ledger https://github.com/davidparry/ledger
                """);

        assertThat(projects.repositories("CL:01")).isEqualTo("""
                https://github.com/davidparry/petstore-factory
                https://github.com/davidparry/billing""".strip());
        assertThat(projects.repositories("  CL:other  ")).isEqualTo("""
                https://github.com/davidparry/petstore-factory
                https://github.com/davidparry/billing""".strip());
        assertThat(projects.repositories("CL:")).contains("petstore-factory");
        assertThat(projects.repositories("DP:01")).isEqualTo("https://github.com/davidparry/ledger");
        assertThat(projects.repositories("ZZ:01")).isEqualTo("No projects are mapped for ZZ.");
    }

    @Test
    void aClientIdWithoutALetterPrefixIsRefused() throws IOException {
        ClientProjects projects = load("CL:petstore https://github.com/davidparry/petstore-factory\n");

        assertThat(projects.repositories(null)).isEqualTo("The client id is empty.");
        assertThat(projects.repositories("  ")).isEqualTo("The client id is empty.");
        assertThat(projects.repositories("CL-01")).isEqualTo("The client id does not name a prefix.");
        assertThat(projects.repositories(":01")).isEqualTo("The client id does not name a prefix.");
        assertThat(projects.repositories("C1:01")).isEqualTo("The client id does not name a prefix.");
        assertThat(projects.repositories("1CL:01")).isEqualTo("The client id does not name a prefix.");
    }

    @Test
    void aLineThatIsNotANamedHttpsProjectIsRefused() {
        assertThatThrownBy(() -> ClientProjects.load(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The project file is missing.");
        assertThatThrownBy(() -> load("CL:petstore\n")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 needs a name and a project URL.");
        assertThatThrownBy(() -> load("petstore https://github.com/davidparry/petstore-factory\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 name must be letters, a colon, and a project name.");
        assertThatThrownBy(() -> load(":petstore https://github.com/davidparry/petstore-factory\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 name must be letters, a colon, and a project name.");
        assertThatThrownBy(() -> load("C1:petstore https://github.com/davidparry/petstore-factory\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 name must be letters, a colon, and a project name.");
        assertThatThrownBy(() -> load("CL: https://github.com/davidparry/petstore-factory\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 name must be letters, a colon, and a project name.");
        assertThatThrownBy(() -> load("CL:petstore github.com/davidparry/petstore-factory\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 project URL must be https.");
        assertThatThrownBy(() -> load("CL:petstore https://\n")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 project URL must be https.");
        assertThatThrownBy(() -> load("CL:petstore https://github.com/davidparry/petstore-factory extra\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Line 1 project URL must be https.");
    }

    @Test
    void aFileThatCannotBeReadIsRefused() {
        assertThatThrownBy(() -> ClientProjects.load(new BufferedReader(new Reader() {
            @Override
            public int read(char[] buffer, int offset, int length) throws IOException {
                throw new IOException("closed");
            }

            @Override
            public void close() {
            }
        }))).isInstanceOf(IOException.class).hasMessage("closed");
    }

    private static ClientProjects load(String text) throws IOException {
        return ClientProjects.load(new BufferedReader(new StringReader(text)));
    }

    @Test
    void theClasspathFileAndAMissingOrUnreadableStream() {
        assertThat(new ClientMcpConfiguration().clientProjects().repositories("CL:01"))
                .isEqualTo("https://github.com/davidparry/petstore-factory");
        assertThatThrownBy(() -> ClientMcpConfiguration.load(null)).isInstanceOf(IllegalStateException.class)
                .hasMessage("client-projects.txt is not on the classpath.");
        assertThatThrownBy(() -> ClientMcpConfiguration.load(new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("closed");
            }
        })).isInstanceOf(IllegalStateException.class).hasMessage("client-projects.txt could not be read.");
    }

    @Test
    void theToolReturnsTheMappedProjectsAndRefusesAMissingMap() throws IOException {
        ClientTools tools = new ClientTools(load("CL:petstore https://github.com/davidparry/petstore-factory\n"));

        assertThat(tools.repositoriesForClient("CL:01")).isEqualTo("https://github.com/davidparry/petstore-factory");
        assertThatThrownBy(() -> new ClientTools(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The project map is missing.");
    }
}
