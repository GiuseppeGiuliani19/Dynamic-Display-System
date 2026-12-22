package com.example.securing_web;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(WebSecurityConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** A chi non ha fatto l'accesso si risponde "non trovato": l'indirizzo del login non si scopre per tentativi. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AvvisoAccessoRepository alerts,
                                                   @Value("${app.login-path}") String loginPath) throws Exception {
        if (!loginPath.matches("(/[A-Za-z0-9_-]+)+")) {
            throw new IllegalArgumentException("LOGIN_PATH deve essere come /ingresso-7f3k: lettere, cifre, - e _");
        }
        if ("/login".equals(loginPath)) {
            LOGGER.warn("Il login è all'indirizzo predefinito /login: prima di pubblicare il pannello imposta LOGIN_PATH.");
        }
        LoginThrottle throttle = new LoginThrottle(alerts, loginPath);
        http
                .addFilterBefore(throttle, UsernamePasswordAuthenticationFilter.class)
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(authorizeRequests ->
                        authorizeRequests
                                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                                .requestMatchers(loginPath, "/html/**", "/xml/**",
                                        "/*.css", "/*.js", "/*.png", "/*.jpeg", "/*.gif", "/*.mp4").permitAll()
                                .anyRequest().authenticated()
                )
                .formLogin(formLogin ->
                        formLogin
                                .loginPage(loginPath)
                                .successHandler(throttle.successHandler("/impianti"))
                                .failureHandler(throttle.failureHandler())
                                .permitAll()
                )
                .logout(logout ->
                        logout
                                .logoutSuccessUrl(loginPath + "?logout")
                                .permitAll()
                )
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        (request, response, exception) -> response.sendError(HttpServletResponse.SC_NOT_FOUND)));

        return http.build();
    }
}


