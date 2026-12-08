package com.davidparry.factory.clientmcp;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The project URLs for a client. Each line of the file names one project as {@code prefix:name}
 * and one https URL. A client id uses the letters before its first colon, and every project with
 * that prefix is returned.
 */
public final class ClientProjects {

    private final Map<String, List<String>> urls;

    private ClientProjects(Map<String, List<String>> urls) {
        this.urls = urls;
    }

    /** Reads the map. A blank line or a {@code #} comment is skipped. */
    public static ClientProjects load(BufferedReader reader) throws IOException {
        if (reader == null) {
            throw new IllegalArgumentException("The project file is missing.");
        }
        Map<String, List<String>> urls = new LinkedHashMap<>();
        String line;
        int number = 0;
        while ((line = reader.readLine()) != null) {
            number++;
            String text = line.trim();
            if (text.isEmpty() || text.charAt(0) == '#') {
                continue;
            }
            int space = text.indexOf(' ');
            if (space < 0) {
                throw new IllegalArgumentException("Line " + number + " needs a name and a project URL.");
            }
            String name = text.substring(0, space);
            String url = text.substring(space + 1).trim();
            String prefix = prefix(name);
            if (prefix == null || name.length() == prefix.length() + 1) {
                throw new IllegalArgumentException(
                        "Line " + number + " name must be letters, a colon, and a project name.");
            }
            if (!url.startsWith("https://") || url.length() == "https://".length() || url.contains(" ")) {
                throw new IllegalArgumentException("Line " + number + " project URL must be https.");
            }
            List<String> projects = urls.computeIfAbsent(prefix, key -> new ArrayList<>());
            if (!projects.contains(url)) {
                projects.add(url);
            }
        }
        Map<String, List<String>> frozen = new LinkedHashMap<>();
        urls.forEach((key, value) -> frozen.put(key, List.copyOf(value)));
        return new ClientProjects(Map.copyOf(frozen));
    }

    /**
     * The project URLs for {@code clientId}, one per line. The letters before the first colon
     * choose the prefix.
     */
    public String repositories(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            return "The client id is empty.";
        }
        String prefix = prefix(clientId.trim());
        if (prefix == null) {
            return "The client id does not name a prefix.";
        }
        List<String> projects = this.urls.get(prefix);
        if (projects == null) {
            return "No projects are mapped for " + prefix + ".";
        }
        return String.join("\n", projects);
    }

    /** The letters before the first colon, or null when those characters are not letters. */
    private static String prefix(String name) {
        int colon = name.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        String letters = name.substring(0, colon);
        for (int i = 0; i < letters.length(); i++) {
            if (!Character.isLetter(letters.charAt(i))) {
                return null;
            }
        }
        return letters;
    }
}
