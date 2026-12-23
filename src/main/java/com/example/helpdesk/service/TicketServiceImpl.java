package com.example.helpdesk.service;

import com.example.helpdesk.domain.*;
import com.example.helpdesk.domain.TicketEvent.*;
import com.example.helpdesk.dto.TicketDetail;
import com.example.helpdesk.dto.TicketFilter;
import com.example.helpdesk.dto.TicketPage;
import com.example.helpdesk.dto.TicketForm;
import com.example.helpdesk.dto.TicketStats;
import com.example.helpdesk.dto.TicketSummary;
import com.example.helpdesk.exception.InvalidTransitionException;
import com.example.helpdesk.exception.NotFoundException;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.repository.TicketRepository;
import com.example.helpdesk.service.notification.NotificationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DIP : dépend d'abstractions (repositories, NotificationService), injectées par constructeur.
 * Implémente deux petites interfaces (ISP) : lecture et écriture.
 */
@Service
public class TicketServiceImpl implements TicketQueryService, TicketCommandService {

    private final TicketRepository tickets;
    private final AppUserRepository users;
    private final SlaCalculator sla;
    private final NotificationService notifier;

    public TicketServiceImpl(TicketRepository tickets,
                             AppUserRepository users,
                             SlaCalculator sla,
                             @Qualifier("virtual") NotificationService notifier) {
        this.tickets = tickets;
        this.users = users;
        this.sla = sla;
        this.notifier = notifier;
    }

    // ───────────── Commandes ─────────────

    @Override
    @Transactional
    public Long create(TicketForm form) {
        AppUser requester = users.findById(form.getRequesterId())
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable : " + form.getRequesterId()));

        LocalDateTime now = LocalDateTime.now();
        Ticket t = new Ticket();
        t.setTitle(form.getTitle());
        t.setDescription(form.getDescription());
        t.setPriority(form.getPriority());
        t.setRequester(requester);
        t.setCreatedAt(now);
        t.setDueAt(now.plus(sla.deadlineFor(form.getPriority())));
        t.addHistory(TicketEventDescriber.describe(new Created(t.getTitle(), t.getPriority())));

        Ticket saved = tickets.save(t);
        notifier.notify(requester.getEmail(), "Votre ticket #" + saved.getId() + " a bien été créé.");
        return saved.getId();
    }

    @Override
    @Transactional
    public void assign(Long ticketId, Long agentId) {
        Ticket t = getTicket(ticketId);
        AppUser agent = users.findById(agentId)
                .orElseThrow(() -> new NotFoundException("Agent introuvable : " + agentId));
        if (agent.getRole() != Role.AGENT) {
            throw new IllegalArgumentException(agent.getFullName() + " n'est pas un agent.");
        }
        t.setAssignee(agent);
        t.addHistory(TicketEventDescriber.describe(new Assigned(new UserRef(agent.getId(), agent.getFullName()))));

        if (t.getStatus() == TicketStatus.OPEN) {      // un ticket pris en charge passe automatiquement en cours
            moveTo(t, TicketStatus.IN_PROGRESS);
        }
        tickets.save(t);
        notifier.notify(agent.getEmail(), "Le ticket #" + t.getId() + " vous a été assigné.");
    }

    @Override
    @Transactional
    public void changeStatus(Long ticketId, TicketStatus newStatus) {
        Ticket t = getTicket(ticketId);
        moveTo(t, newStatus);
        tickets.save(t);
        notifier.notify(t.getRequester().getEmail(),
                "Ticket #" + t.getId() + " : nouveau statut " + newStatus);
    }

    @Override
    @Transactional
    public void escalate(Long ticketId, Priority newPriority) {
        Ticket t = getTicket(ticketId);
        Priority old = t.getPriority();
        t.setPriority(newPriority);
        t.setDueAt(t.getCreatedAt().plus(sla.deadlineFor(newPriority)));
        t.addHistory(TicketEventDescriber.describe(new Escalated(old, newPriority)));
        tickets.save(t);
    }

    // ───────────── Requêtes ─────────────

    @Override
    @Transactional(readOnly = true)
    public List<TicketSummary> findAll() {
        LocalDateTime now = LocalDateTime.now();
        return tickets.findAllByOrderByCreatedAtDesc().stream().map(t -> TicketMapper.toSummary(t, now)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketSummary> findByRequester(Long requesterId) {
        LocalDateTime now = LocalDateTime.now();
        return tickets.findByRequesterIdOrderByCreatedAtDesc(requesterId).stream()
                .map(t -> TicketMapper.toSummary(t, now)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TicketDetail findById(Long id) {
        return TicketMapper.toDetail(getTicket(id), LocalDateTime.now());
    }

    @Override
    @Transactional(readOnly = true)
    public TicketStats stats() {
        long overdue = findAll().stream().filter(TicketSummary::overdue).count();
        return new TicketStats(tickets.countByStatus(TicketStatus.OPEN),
                tickets.countByStatus(TicketStatus.IN_PROGRESS),
                tickets.countByStatus(TicketStatus.RESOLVED),
                tickets.countByStatus(TicketStatus.CLOSED), overdue);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketPage search(TicketFilter filter, int page, int size, String sort) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size, sortFor(sort));
        Page<Ticket> result = tickets.findAll(TicketSpecifications.filter(filter), pageable);
        LocalDateTime now = LocalDateTime.now();
        return new TicketPage(
                result.getContent().stream().map(t -> TicketMapper.toSummary(t, now)).toList(),
                result.getNumber(), result.getTotalPages(), result.getTotalElements(), size);
    }

    // ───────────── Interne

    /** Liste blanche des tris autorisés (évite d'exposer n'importe quel champ). */
    private Sort sortFor(String sort) {
        return switch (sort == null ? "" : sort) {
            case "dueAt" -> Sort.by("dueAt").ascending();
            case "title" -> Sort.by("title").ascending();
            default -> Sort.by("createdAt").descending();
        };
    }

    private Ticket getTicket(Long id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket introuvable : " + id));
    }

    private void moveTo(Ticket t, TicketStatus target) {
        TicketStatus from = t.getStatus();
        if (!from.canMoveTo(target)) {
            throw new InvalidTransitionException(from, target);
        }
        t.setStatus(target);
        t.addHistory(TicketEventDescriber.describe(new StatusChanged(from, target)));
    }
}
