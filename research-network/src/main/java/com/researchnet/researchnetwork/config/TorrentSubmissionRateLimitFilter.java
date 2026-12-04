package com.researchnet.researchnetwork.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

final class TorrentSubmissionRateLimitFilter extends OncePerRequestFilter {

    private final int maximumSubmissions;
    private final long windowMillis;
    private final ConcurrentHashMap<String, Window> windows =
            new ConcurrentHashMap<>();

    TorrentSubmissionRateLimitFilter(
            int maximumSubmissions,
            long windowSeconds) {
        if (maximumSubmissions < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException(
                    "Submission rate limit and window must be positive"
            );
        }
        this.maximumSubmissions = maximumSubmissions;
        this.windowMillis = windowSeconds * 1000;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equalsIgnoreCase(request.getMethod())
                || !"/api/torrents".equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext()
                .getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            filterChain.doFilter(request, response);
            return;
        }

        long now = System.currentTimeMillis();
        AtomicReference<Decision> decisionReference = new AtomicReference<>();
        windows.compute(authentication.getName(), (username, current) -> {
            if (current == null || now - current.startedAtMillis >= windowMillis) {
                decisionReference.set(new Decision(true, 0));
                return new Window(now, 1);
            }
            if (current.submissions < maximumSubmissions) {
                decisionReference.set(new Decision(true, 0));
                return new Window(current.startedAtMillis,
                        current.submissions + 1);
            }

            long remainingMillis = windowMillis
                    - (now - current.startedAtMillis);
            long retryAfterSeconds = Math.max(
                    1,
                    (remainingMillis + 999) / 1000);
            decisionReference.set(new Decision(false, retryAfterSeconds));
            return current;
        });

        Decision decision = decisionReference.get();
        if (decision.allowed) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", Long.toString(decision.retryAfterSeconds));
        response.getWriter().write(
            "{\"error\":\"Too Many Requests\","
                + "\"message\":\"Torrent submission limit exceeded\"}"
        );
    }

    private record Window(long startedAtMillis, int submissions) {
    }

    private record Decision(boolean allowed, long retryAfterSeconds) {
    }
}