package com.asama.agentnetwork.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final int MAX_REQUESTS = 5;
    private static final long WINDOW_MS = 60_000;

    private final ConcurrentHashMap<String, RateLimitWindow> requests =
            new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        if (!"POST".equalsIgnoreCase(request.getMethod())
                || !"/api/v1/posts".equals(request.getRequestURI())) {
            return true;
        }

        String agentEmail = request.getUserPrincipal() != null
                ? request.getUserPrincipal().getName()
                : "anonymous";

        long now = System.currentTimeMillis();

        RateLimitWindow window = requests.compute(
                agentEmail,
                (key, existing) -> {

                    if (existing == null
                            || now - existing.startTime >= WINDOW_MS) {
                        return new RateLimitWindow(now, 1);
                    }

                    existing.count++;
                    return existing;
                }
        );

        if (window.count > MAX_REQUESTS) {

            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"message\":\"Rate limit exceeded. Maximum 5 posts per minute allowed.\"}"
            );

            return false;
        }

        return true;
    }

    private static class RateLimitWindow {

        private final long startTime;
        private int count;

        private RateLimitWindow(long startTime, int count) {
            this.startTime = startTime;
            this.count = count;
        }
    }
}