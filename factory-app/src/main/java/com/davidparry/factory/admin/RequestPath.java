package com.davidparry.factory.admin;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.util.UrlPathHelper;

/**
 * The decoded, semicolon-stripped, dot-normalized path a filter matches. {@code getRequestURI()} is
 * the raw request target, so {@code /%61pi/runs} and {@code /api;x=1/runs} would miss a prefix check
 * and still reach the handler. A path that cannot be decoded, or that walks above the root, is
 * empty, and the filter treats that as a match.
 */
public final class RequestPath {

    private RequestPath() {
    }

    /** Empty when the path cannot be decoded or normalized, so a caller fails closed. */
    public static Optional<String> within(HttpServletRequest request) {
        try {
            return Optional.ofNullable(normalize(UrlPathHelper.defaultInstance.getPathWithinApplication(request)));
        }
        catch (RuntimeException failed) {
            return Optional.empty();
        }
    }

    /** Whether {@code path} is {@code prefix} or a slash-separated child of it. */
    static boolean atOrUnder(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private static String normalize(String path) {
        Deque<String> parts = new ArrayDeque<>();
        for (String segment : path.split("/", -1)) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                if (parts.isEmpty()) {
                    return null;
                }
                parts.removeLast();
                continue;
            }
            parts.addLast(segment);
        }
        return parts.isEmpty() ? "/" : "/" + String.join("/", parts);
    }
}
