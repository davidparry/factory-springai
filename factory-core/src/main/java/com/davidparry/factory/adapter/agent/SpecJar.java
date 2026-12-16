package com.davidparry.factory.adapter.agent;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

import org.springframework.core.io.ClassPathResource;
import org.springframework.util.ResourceUtils;

/**
 * The factory-spec-mcp jar as a file {@code java -jar} can start, from {@code factory.spec.jar}: a
 * {@code classpath:} location, as the jar bundled in the application is, or a file path or {@code file:}
 * URL. A jar on the classpath that is a file already is started where it is; one packed inside the
 * application is copied out once, to a temporary file removed when the JVM exits. The location is
 * resolved the first time a server starts, so a factory that never opens a catalog never looks.
 */
public final class SpecJar implements Supplier<String> {

    /** Where the application carries the jar its build bundles. */
    public static final String BUNDLED = "classpath:spec/factory-spec-mcp.jar";

    private final String location;

    private final ClassLoader loader;

    private final Path scratch;

    private String path;

    public SpecJar(String location) {
        this(location, SpecJar.class.getClassLoader(), Path.of(System.getProperty("java.io.tmpdir")));
    }

    SpecJar(String location, ClassLoader loader, Path scratch) {
        this.location = location == null || location.isBlank() ? BUNDLED : location.strip();
        this.loader = loader;
        this.scratch = scratch;
    }

    /** The jar's path, copied out of the application the first time it is asked for when it has to be. */
    @Override
    public synchronized String get() {
        if (this.path == null) {
            try {
                this.path = resolve();
            }
            catch (IOException ex) {
                throw new IllegalStateException("The spec MCP server jar " + this.location + " could not be copied"
                        + " out of the application: " + ex.getMessage(), ex);
            }
        }
        return this.path;
    }

    private String resolve() throws IOException {
        if (!this.location.startsWith(ResourceUtils.CLASSPATH_URL_PREFIX)) {
            File file = ResourceUtils.getFile(this.location);
            if (!file.isFile()) {
                throw missing();
            }
            return file.getAbsolutePath();
        }
        ClassPathResource resource = new ClassPathResource(
                this.location.substring(ResourceUtils.CLASSPATH_URL_PREFIX.length()), this.loader);
        if (!resource.exists()) {
            throw missing();
        }
        if (resource.isFile()) {
            return resource.getFile().getAbsolutePath();
        }
        Path copy = Files.createTempFile(this.scratch, "factory-spec-mcp", ".jar");
        copy.toFile().deleteOnExit();
        try (InputStream in = resource.getInputStream()) {
            Files.copy(in, copy, StandardCopyOption.REPLACE_EXISTING);
        }
        return copy.toString();
    }

    private IllegalStateException missing() {
        return new IllegalStateException("The spec MCP server jar " + this.location + " is not there: build"
                + " factory-app, which bundles factory-spec-mcp, or set factory.spec.jar (SPEC_MCP_JAR) to the jar.");
    }
}
