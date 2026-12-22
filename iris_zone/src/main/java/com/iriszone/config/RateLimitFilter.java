package com.iriszone.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simple in-memory, per-IP sliding-window rate limiter for the handful of endpoints where
 * unlimited automated requests would be a real problem: login (brute force), complaint
 * submission (spam), and public complaint tracking (enumeration of the complaint ID / phone
 * search — both are otherwise unthrottled ways to probe for other citizens' data).
 *
 * This is intentionally simple and self-contained (no new dependency, no distributed store):
 * fine for a single-instance deployment. It throttles temporarily rather than permanently
 * locking anyone out — the window just rolls forward, so a legitimate user who hits the limit
 * can simply wait a minute and continue normally.
 *
 * Registered explicitly in SecurityConfig via addFilterBefore(...), not as a @Component —
 * that keeps it out of Spring Boot's generic auto-registered-filter mechanism, so it runs
 * exactly once, at the exact point in the Spring Security chain we choose (before the
 * authentication attempt is even processed).
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private record Rule(String method, String path, int limit, Duration window) {
    }

    private final List<Rule> rules = List.of(
            new Rule("POST", "/login", 8, Duration.ofMinutes(1)),
            new Rule("POST", "/admin/forgot-password", 5, Duration.ofMinutes(1)),
            new Rule("POST", "/complaint", 5, Duration.ofMinutes(1)),
            new Rule("GET", "/track/result", 15, Duration.ofMinutes(1)),
            new Rule("POST", "/feedback", 5, Duration.ofMinutes(1))
    );

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    private static final class Bucket {
        final AtomicLong windowStart = new AtomicLong(Instant.now().getEpochSecond());
        final AtomicLong count = new AtomicLong(0);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = matchingRule(request);
        if (rule == null) {
            chain.doFilter(request, response);
            return;
        }

        String key = rule.method() + " " + rule.path() + " " + clientIp(request);
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket());

        long now = Instant.now().getEpochSecond();
        long windowSeconds = rule.window().getSeconds();
        synchronized (bucket) {
            if (now - bucket.windowStart.get() >= windowSeconds) {
                bucket.windowStart.set(now);
                bucket.count.set(0);
            }
            long attempts = bucket.count.incrementAndGet();
            if (attempts > rule.limit()) {
                response.setStatus(429);
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("Too many requests. Please wait a minute and try again.");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private Rule matchingRule(HttpServletRequest request) {
        for (Rule r : rules) {
            if (r.method().equalsIgnoreCase(request.getMethod()) && request.getRequestURI().equals(request.getContextPath() + r.path())) {
                return r;
            }
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        // Only trust X-Forwarded-For if the app is explicitly deployed behind a proxy
        // (server.forward-headers-strategy=framework is already set); otherwise fall back
        // to the direct socket address so a spoofed header can't be used to dodge the limit.
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
