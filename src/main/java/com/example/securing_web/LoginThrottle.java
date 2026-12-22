package com.example.securing_web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Dopo 10 password sbagliate in 15 minuti dallo stesso indirizzo, l'accesso si ferma. */
class LoginThrottle extends OncePerRequestFilter {

    static final int LIMIT = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(request.getMethod()) && "/login".equals(request.getServletPath())
                && recent(request.getRemoteAddr()) >= LIMIT) {
            response.sendRedirect(request.getContextPath() + "/login?bloccato");
            return;
        }
        chain.doFilter(request, response);
    }

    SimpleUrlAuthenticationFailureHandler failureHandler() {
        return new SimpleUrlAuthenticationFailureHandler("/login?error") {
            @Override
            public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                                AuthenticationException exception) throws IOException, ServletException {
                failures.compute(request.getRemoteAddr(), (address, times) -> {
                    Deque<Instant> list = times == null ? new ArrayDeque<>() : times;
                    list.addLast(Instant.now());
                    if (list.size() > LIMIT) {
                        list.removeFirst();
                    }
                    return list;
                });
                super.onAuthenticationFailure(request, response, exception);
            }
        };
    }

    private int recent(String address) {
        Instant limit = Instant.now().minus(WINDOW);
        failures.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                return entry.getValue().isEmpty() || entry.getValue().peekLast().isBefore(limit);
            }
        });
        int[] count = {0};
        failures.computeIfPresent(address, (key, times) -> {
            count[0] = (int) times.stream().filter(limit::isBefore).count();
            return times;
        });
        return count[0];
    }
}
