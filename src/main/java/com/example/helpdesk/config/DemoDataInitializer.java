package com.example.helpdesk.config;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.Role;
import com.example.helpdesk.domain.Ticket;
import com.example.helpdesk.dto.TicketForm;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.repository.TicketRepository;
import com.example.helpdesk.service.TicketCommandService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Profil "demo" : ajoute un ticket critique déjà hors délai pour la présentation. */
@Component
@Profile("demo & !prod")
@Order(2)
public class DemoDataInitializer implements CommandLineRunner {

    private final AppUserRepository users;
    private final TicketRepository tickets;
    private final TicketCommandService commands;

    public DemoDataInitializer(AppUserRepository users, TicketRepository tickets, TicketCommandService commands) {
        this.users = users;
        this.tickets = tickets;
        this.commands = commands;
    }

    @Override
    public void run(String... args) {
        TicketForm form = new TicketForm();
        form.setTitle("Serveur en panne en production");
        form.setDescription("Plus aucun client ne peut commander.");
        form.setPriority(Priority.CRITICAL);
        form.setRequesterId(users.findByRole(Role.CLIENT).getFirst().getId());

        Ticket ticket = tickets.findById(commands.create(form)).orElseThrow();
        ticket.setCreatedAt(LocalDateTime.now().minusHours(5));
        ticket.setDueAt(LocalDateTime.now().minusHours(3));
        tickets.save(ticket);
    }
}
