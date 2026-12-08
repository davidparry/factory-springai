package com.davidparry.factory.domain.readiness;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Public https repository URLs in the shape {@code factory-git-mcp} checks out: {@code https}
 * with a host, an owner and a name, and no user, query or fragment. SSH and plain http are not
 * repositories this factory can check out. A host whose first label is {@code api} is an endpoint
 * in the story, not a repository.
 */
public final class RepositoryUrls {

    private static final Pattern TOKEN = Pattern.compile("https://[^\\s<>\"'`]+");

    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._-]+");

    private RepositoryUrls() {
    }

    /** One URL the git server can check out, and the repository name used as its directory. */
    public record Found(String url, String name) {
    }

    /** The URLs in {@code text}, in the order they appear, with a repeated URL kept once. */
    public static List<Found> find(String text) {
        Map<String, Found> found = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            Found repository = parse(trim(matcher.group()));
            if (repository != null) {
                found.putIfAbsent(repository.url(), repository);
            }
        }
        return List.copyOf(found.values());
    }

    /**
     * The repositories to check out. The latest answer is the only response that is searched, and
     * it is searched for a git URL. When that answer names one, it is the repository and links in
     * the story are not used. Older answers are never searched. When nobody has answered, or the
     * latest answer names no git URL, the requirements are scanned.
     */
    public static List<Found> in(BoardView board) {
        List<MemoryEntry> answers = board.entries(MemoryId.PRIOR_QA);
        if (!answers.isEmpty()) {
            List<Found> latest = find(answers.getLast().payload());
            if (!latest.isEmpty()) {
                return latest;
            }
        }
        return named(board.entries(MemoryId.REQUIREMENTS));
    }

    private static List<Found> named(List<MemoryEntry> entries) {
        Map<String, Found> found = new LinkedHashMap<>();
        for (MemoryEntry entry : entries) {
            find(entry.payload()).forEach(repository -> found.putIfAbsent(repository.url(), repository));
        }
        return List.copyOf(found.values());
    }

    /** The first DNS label is {@code api}, as in {@code api.chucknorris.io}. */
    private static boolean apiHost(String host) {
        int dot = host.indexOf('.');
        String label = dot < 0 ? host : host.substring(0, dot);
        return label.equals("api");
    }

    /** Trailing sentence punctuation off a matched token, which always keeps its {@code https://}. */
    private static String trim(String token) {
        int end = token.length();
        while (".,;:)]}>".indexOf(token.charAt(end - 1)) >= 0) {
            end--;
        }
        return token.substring(0, end);
    }

    /** The repository {@code token} names, or null. {@link #TOKEN} has already fixed its https scheme. */
    private static Found parse(String token) {
        URI uri;
        try {
            uri = URI.create(token);
        }
        catch (IllegalArgumentException ex) {
            return null;
        }
        if (uri.getUserInfo() != null || uri.getHost() == null || uri.getQuery() != null
                || uri.getFragment() != null) {
            return null;
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (!SAFE.matcher(host).matches() || apiHost(host)) {
            return null;
        }
        String raw = uri.getPath();
        List<String> segments = new ArrayList<>();
        for (String segment : raw.split("/")) {
            if (!segment.isEmpty()) {
                segments.add(segment);
            }
        }
        if (segments.size() != 2) {
            return null;
        }
        String name = segments.get(1);
        if (name.endsWith(".git")) {
            name = name.substring(0, name.length() - 4);
        }
        if (!SAFE.matcher(segments.get(0)).matches() || !SAFE.matcher(name).matches()) {
            return null;
        }
        String url = token;
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith(".git")) {
            url = url.substring(0, url.length() - 4);
        }
        return new Found(url, name);
    }
}
