package com.example.helpdesk.service;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Comment;
import com.example.helpdesk.domain.Ticket;
import com.example.helpdesk.domain.TicketEvent.Commented;
import com.example.helpdesk.domain.TicketEvent.UserRef;
import com.example.helpdesk.domain.TicketEventDescriber;
import com.example.helpdesk.dto.CommentLine;
import com.example.helpdesk.exception.NotFoundException;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.repository.CommentRepository;
import com.example.helpdesk.repository.TicketRepository;
import com.example.helpdesk.service.notification.NotificationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TicketDiscussionServiceImpl implements TicketDiscussionService {

    private static final int MAX_LENGTH = 2000;

    private final CommentRepository comments;
    private final TicketRepository tickets;
    private final AppUserRepository users;
    private final NotificationService notifier;

    public TicketDiscussionServiceImpl(CommentRepository comments, TicketRepository tickets,
                                       AppUserRepository users,
                                       @Qualifier("virtual") NotificationService notifier) {
        this.comments = comments;
        this.tickets = tickets;
        this.users = users;
        this.notifier = notifier;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentLine> comments(Long ticketId) {
        return comments.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .map(c -> new CommentLine(c.getAuthor().getFullName(), c.getAuthor().getRole(),
                        c.getCreatedAt(), c.getContent()))
                .toList();
    }

    @Override
    @Transactional
    public void addComment(Long ticketId, Long authorId, String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Le commentaire est vide.");
        }
        if (content.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Commentaire trop long (" + MAX_LENGTH + " caractères maximum).");
        }
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket introuvable : " + ticketId));
        AppUser author = users.findById(authorId)
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable : " + authorId));

        comments.save(new Comment(ticket, author, content.trim()));
        ticket.addHistory(TicketEventDescriber.describe(new Commented(new UserRef(author.getId(), author.getFullName()))));
        tickets.save(ticket);

        // on prévient "l'autre partie" : le client si l'auteur est un agent, l'agent si l'auteur est le client
        AppUser target = author.getId().equals(ticket.getRequester().getId()) ? ticket.getAssignee() : ticket.getRequester();
        if (target != null) {
            notifier.notify(target.getEmail(), "Nouveau commentaire sur le ticket #" + ticket.getId());
        }
    }
}
