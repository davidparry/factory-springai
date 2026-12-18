package com.davidparry.factory.specmcp.project.runner;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OutputTest {

    private static final Duration WAIT = Duration.ofSeconds(10);

    @Test
    void theOutputKeepsItsLastCharactersAndNoticesALineSayingTheBuildDidNotCompile() {
        String text = "first\n" + "x".repeat(Output.LIMIT) + "\n[ERROR] COMPILATION ERROR :\n";
        Output broken = Output.read(stream(text), List.of("COMPILATION ERROR", "Compilation failure"));
        broken.await(WAIT);
        assertThat(broken.compiled()).isFalse();
        assertThat(broken.tail()).hasSize(Output.LIMIT).endsWith("x\n[ERROR] COMPILATION ERROR :\n")
            .doesNotContain("first");

        Output clean = Output.read(stream("BUILD SUCCESS"), List.of("COMPILATION ERROR"));
        clean.await(WAIT);
        assertThat(clean.compiled()).isTrue();
        assertThat(clean.tail()).isEqualTo("BUILD SUCCESS\n");
    }

    @Test
    void anOutputThatCannotBeReadToItsEndSaysSo() {
        InputStream failing = new InputStream() {

            @Override
            public int read() throws IOException {
                throw new IOException("pipe closed");
            }
        };
        Output output = Output.read(failing, List.of());
        output.await(WAIT);
        assertThat(output.tail()).isEqualTo("[the output could not be read to its end: pipe closed]\n");
    }

    @Test
    void anInterruptedWaitReturnsAndKeepsTheInterrupt() throws IOException {
        PipedOutputStream writer = new PipedOutputStream();
        Output output = Output.read(new PipedInputStream(writer), List.of());
        Thread.currentThread().interrupt();
        output.await(WAIT);
        assertThat(Thread.interrupted()).isTrue();
        writer.write("done\n".getBytes(StandardCharsets.UTF_8));
        writer.close();
        output.await(WAIT);
        assertThat(output.tail()).isEqualTo("done\n");
    }

    private static InputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
