package com.example.helpdesk.config;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.Role;
import com.example.helpdesk.domain.TicketStatus;
import com.example.helpdesk.dto.TicketForm;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.service.TicketCommandService;
import com.example.helpdesk.service.TicketDiscussionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Données de démonstration (tous les comptes ont le mot de passe « password123 »). Pas en profil prod. */
@Component
@org.springframework.core.annotation.Order(1)
@Profile("!prod")
public class DataInitializer implements CommandLineRunner {

    public static final String DEMO_PASSWORD = "password123";

    private final AppUserRepository users;
    private final TicketCommandService commands;
    private final TicketDiscussionService discussion;
    private final PasswordEncoder encoder;

    public DataInitializer(AppUserRepository users, TicketCommandService commands,
                           TicketDiscussionService discussion, PasswordEncoder encoder) {
        this.users = users;
        this.commands = commands;
        this.discussion = discussion;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        String hash = encoder.encode(DEMO_PASSWORD);
        users.save(new AppUser("Admin Système", "admin@helpdesk.local", Role.ADMIN, hash));
        AppUser alice = users.save(new AppUser("Alice Ben Salah", "alice@client.tn", Role.CLIENT, hash));
        AppUser karim = users.save(new AppUser("Karim Trabelsi", "karim@client.tn", Role.CLIENT, hash));
        AppUser sarah = users.save(new AppUser("Sarah Gharbi", "sarah@helpdesk.local", Role.AGENT, hash));
        users.save(new AppUser("Omar Jlassi", "omar@helpdesk.local", Role.AGENT, hash));

        Long t1 = commands.create(form("Impossible de se connecter", "Erreur 500 à la connexion.", Priority.HIGH, alice));
        commands.create(form("Facture en double", "Deux prélèvements pour la même commande.", Priority.MEDIUM, karim));
        Long t3 = commands.create(form("Question sur mon abonnement", "Comment changer de formule ?", Priority.LOW, alice));

        commands.assign(t1, sarah.getId());
        discussion.addComment(t1, alice.getId(), "Le problème arrive depuis ce matin, sur Chrome.");
        discussion.addComment(t1, sarah.getId(), "Merci, nous avons identifié la cause et déployé un correctif.");
        commands.changeStatus(t1, TicketStatus.RESOLVED);
        commands.changeStatus(t3, TicketStatus.CLOSED);
    }

    private TicketForm form(String title, String desc, Priority p, AppUser requester) {
        TicketForm f = new TicketForm();
        f.setTitle(title);
        f.setDescription(desc);
        f.setPriority(p);
        f.setRequesterId(requester.getId());
        return f;
    }
}
