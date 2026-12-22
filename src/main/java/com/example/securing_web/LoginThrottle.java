package com.example.securing_web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dopo 5 password sbagliate in 15 minuti l'indirizzo si ferma; dal sesto tentativo parte un avviso.
 * Si blocca l'indirizzo e non l'account: altrimenti chiunque potrebbe chiudere fuori il vero proprietario.
 */
class LoginThrottle extends OncePerRequestFilter {

    static final int LIMIT = 5;
    private static final int MAX_PER_KEY = 50;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Logger LOGGER = LoggerFactory.getLogger(LoginThrottle.class);

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final AvvisoAccessoRepository alerts;
    private final String loginPath;

    LoginThrottle(AvvisoAccessoRepository alerts, String loginPath) {
        this.alerts = alerts;
        this.loginPath = loginPath;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(request.getMethod()) && loginPath.equals(request.getServletPath())) {
            forgetOld();
            // Si conta prima di controllare la password: cento richieste nello stesso istante non passano tutte
            int sameAddress = add("indirizzo " + request.getRemoteAddr());
            if (sameAddress > LIMIT) {
                report(request, sameAddress);
                response.sendRedirect(request.getContextPath() + loginPath + "?bloccato");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    AuthenticationFailureHandler failureHandler() {
        return new SimpleUrlAuthenticationFailureHandler(loginPath + "?error") {
            @Override
            public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                                AuthenticationException exception) throws IOException, ServletException {
                report(request, 0);
                super.onAuthenticationFailure(request, response, exception);
            }
        };
    }

    AuthenticationSuccessHandler successHandler(String url) {
        return new SimpleUrlAuthenticationSuccessHandler(url) {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                Authentication authentication) throws IOException, ServletException {
                attempts.computeIfPresent("indirizzo " + request.getRemoteAddr(), (key, times) -> {
                    times.pollLast(); // La password era giusta: non è un errore
                    return times.isEmpty() ? null : times;
                });
                super.onAuthenticationSuccess(request, response, authentication);
            }
        };
    }

    private void report(HttpServletRequest request, int sameAddress) {
        if (sameAddress > MAX_PER_KEY) {
            return; // Chi insiste non deve riempire la memoria
        }
        String given = request.getParameter("username");
        String username = given == null ? "" : given.replaceAll("\\p{Cntrl}", "");
        username = username.substring(0, Math.min(username.length(), 150));
        // Anche tanti indirizzi diversi contro lo stesso account fanno scattare l'avviso
        boolean sixth = !username.isBlank() && add("utente " + username) == LIMIT + 1;
        if (!sixth && sameAddress != LIMIT + 1) {
            return;
        }
        String address = request.getRemoteAddr();
        if (add("avviso " + address + " " + username) > 1) {
            return; // Il sesto errore dell'indirizzo e quello dell'utente possono arrivare insieme: basta un avviso
        }
        LOGGER.warn("Più di {} accessi falliti: indirizzo {}, utente '{}'", LIMIT, address, username);
        try {
            alerts.deleteByQuandoBefore(LocalDateTime.now().minusDays(30));
            alerts.save(new AvvisoAccesso(address, username, LocalDateTime.now()));
        } catch (RuntimeException e) {
            LOGGER.error("Avviso non salvato", e); // Il blocco vale comunque
        }
    }

    /** Aggiunge un tentativo e dice quanti sono, fino a uno oltre il massimo. */
    private int add(String key) {
        int[] size = {0};
        attempts.compute(key, (k, times) -> {
            Deque<Instant> list = times == null ? new ArrayDeque<>() : times;
            if (list.size() == MAX_PER_KEY) {
                size[0] = MAX_PER_KEY + 1;
            } else {
                list.addLast(Instant.now());
                size[0] = list.size();
            }
            return list;
        });
        return size[0];
    }

    private void forgetOld() {
        Instant limit = Instant.now().minus(WINDOW);
        for (String key : attempts.keySet()) {
            attempts.computeIfPresent(key, (k, times) -> {
                times.removeIf(limit::isAfter);
                return times.isEmpty() ? null : times;
            });
        }
    }
}
