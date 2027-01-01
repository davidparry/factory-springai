package com.davidparry.factory.hitl;

import java.io.IOException;

import org.springframework.web.filter.OncePerRequestFilter;

import com.davidparry.factory.admin.RequestPath;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Every reply under {@code /api/hitl} is kept out of caches, sends no referrer, and asks search
 * engines not to index it, whatever produced it, because a request's page is a capability. The path
 * is the decoded, normalized one, so an encoded form still gets the headers. A path that cannot be
 * decoded still gets them.
 */
public class HitlHeaders extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return RequestPath.within(request).map(path -> !path.startsWith("/api/hitl/")).orElse(false);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-Robots-Tag", "noindex");
        response.setHeader("X-Content-Type-Options", "nosniff");
        chain.doFilter(request, response);
    }
}
