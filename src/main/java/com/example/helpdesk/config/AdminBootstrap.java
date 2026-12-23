package com.example.helpdesk.config;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Role;
import com.example.helpdesk.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** En production : crée un premier administrateur si la base est vide (mot de passe via ADMIN_PASSWORD). */
@Component
@Profile("prod")
public class AdminBootstrap implements CommandLineRunner {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final String adminPassword;

    public AdminBootstrap(AppUserRepository users, PasswordEncoder encoder,
                          @Value("${app.admin-password:}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (users.count() == 0) {
            if (adminPassword.isBlank()) {
                throw new IllegalStateException("Définissez la variable d'environnement ADMIN_PASSWORD.");
            }
            users.save(new AppUser("Administrateur", "admin@helpdesk.local", Role.ADMIN, encoder.encode(adminPassword)));
        }
    }
}
