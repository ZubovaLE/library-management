package com.zubova.library.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class HttpRequestLoggingFilter extends OncePerRequestFilter {

    private static final Set<String> QUERY_PARAMETERS = Set.of(
            "page", "size", "sort", "title", "author", "authorId", "isbn",
            "publicationYear", "available", "firstName", "lastName", "email", "phone"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startTime = System.nanoTime();
        boolean completed = false;

        try {
            filterChain.doFilter(request, response);
            completed = true;
        } finally {
            Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);

            List<String> parameters = completed && "GET".equals(request.getMethod())
                    ? request.getParameterMap().keySet().stream()
                    .filter(QUERY_PARAMETERS::contains)
                    .sorted()
                    .toList()
                    : List.of();

            log.info("HTTP method={} route={} parameters={} status={} durationMs={}",
                    request.getMethod(),
                    route == null ? "unmapped" : route,
                    parameters,
                    completed ? response.getStatus() : "unresolved",
                    (System.nanoTime() - startTime) / 1_000_000);
        }
    }

}