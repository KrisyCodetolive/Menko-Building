package com.menko.building.infrastructure.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@Order(1)
@Slf4j
@ConditionalOnProperty(name = "app.rate-limiting.enabled", havingValue = "true", matchIfMissing = true)
public class RateLimitingFilter implements Filter {

    private static final int AUTH_RPM   = 20;
    private static final int GLOBAL_RPM = 200;

    private final ConcurrentMap<String, Bucket> authBuckets   = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Bucket> globalBuckets = new ConcurrentHashMap<>();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        if (!(request instanceof HttpServletRequest httpRequest)) {
            chain.doFilter(request, response);
            return;
        }

        String clientIp = extractClientIp(httpRequest);
        String path     = httpRequest.getRequestURI();
        boolean allowed;

        if (isAuthPath(path)) {
            allowed = authBuckets.computeIfAbsent(clientIp, k -> createBucket(AUTH_RPM)).tryConsume(1);
        } else {
            allowed = globalBuckets.computeIfAbsent(clientIp, k -> createBucket(GLOBAL_RPM)).tryConsume(1);
        }

        if (!allowed) {
            log.warn("Rate limit dépassé — IP : {} path : {}", clientIp, path);
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            httpResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            httpResponse.getWriter().write(
                    "{\"success\":false,\"error\":{\"code\":\"RATE_LIMIT_EXCEEDED\","
                    + "\"message\":\"Trop de requêtes, veuillez réessayer plus tard\"}}"
            );
            return;
        }

        chain.doFilter(request, response);
    }

    private Bucket createBucket(int requestsPerMinute) {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(requestsPerMinute)
                        .refillGreedy(requestsPerMinute, Duration.ofMinutes(1))
                        .build())
                .build();
    }

    private boolean isAuthPath(String path) {
        return path.startsWith("/api/v1/auth/");
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
