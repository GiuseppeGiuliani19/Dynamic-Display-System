package com.example.securing_web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Su un database vuoto crea il primo utente da ADMIN_USERNAME e ADMIN_PASSWORD. */
@Component
public class FirstUser implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(FirstUser.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;

    public FirstUser(UserRepository users, PasswordEncoder encoder,
                     @Value("${ADMIN_USERNAME:admin}") String username,
                     @Value("${ADMIN_PASSWORD:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        if (password.isBlank()) {
            logger.warn("Nessun utente nel database: imposta ADMIN_PASSWORD e riavvia per creare il primo.");
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        users.save(user);
        logger.info("Creato il primo utente: {}", username);
    }
}
