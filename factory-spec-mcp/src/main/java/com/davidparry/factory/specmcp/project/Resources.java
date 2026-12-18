package com.davidparry.factory.specmcp.project;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import tools.jackson.databind.json.JsonMapper;

/** The data definitions and templates the server was built with, read off its classpath. */
final class Resources {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private Resources() {
    }

    /** Whether the classpath holds {@code path}. */
    static boolean exists(String path) {
        return Resources.class.getResource(path) != null;
    }

    /** The JSON resource at {@code path} as a {@code type}. */
    static <T> T json(String path, Class<T> type) {
        return JSON.readValue(Resources.class.getResourceAsStream(path), type);
    }

    /** The text of the resource at {@code path}. */
    static String text(String path) {
        try (Scanner scanner = new Scanner(Resources.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return scanner.useDelimiter("\\A").next();
        }
    }
}
