package com.davidparry.factory.clientmcp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The project map the client tool reads. The file is {@code client-projects.txt} on the classpath.
 */
@Configuration(proxyBeanMethods = false)
public class ClientMcpConfiguration {

    @Bean
    ClientProjects clientProjects() {
        return load(ClientMcpConfiguration.class.getResourceAsStream("/client-projects.txt"));
    }

    /** Reads {@code in}. A missing stream is the classpath file being absent. */
    static ClientProjects load(InputStream in) {
        if (in == null) {
            throw new IllegalStateException("client-projects.txt is not on the classpath.");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return ClientProjects.load(reader);
        }
        catch (IOException ex) {
            throw new IllegalStateException("client-projects.txt could not be read.", ex);
        }
    }
}
