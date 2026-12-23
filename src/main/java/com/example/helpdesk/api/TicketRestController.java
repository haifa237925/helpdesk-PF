package com.example.helpdesk.api;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.TicketStatus;
import com.example.helpdesk.dto.CommentLine;
import com.example.helpdesk.dto.TicketDetail;
import com.example.helpdesk.dto.TicketFilter;
import com.example.helpdesk.dto.TicketForm;
import com.example.helpdesk.dto.TicketPage;
import com.example.helpdesk.security.AppUserDetails;
import com.example.helpdesk.security.TicketAccessPolicy;
import com.example.helpdesk.service.TicketCommandService;
import com.example.helpdesk.service.TicketDiscussionService;
import com.example.helpdesk.service.TicketQueryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** API REST JSON (authentification HTTP Basic). */
@RestController
@RequestMapping("/api/tickets")
public class TicketRestController {

    private final TicketQueryService queries;
    private final TicketCommandService commands;
    private final TicketDiscussionService discussion;
    private final TicketAccessPolicy access;

    public TicketRestController(TicketQueryService queries, TicketCommandService commands,
                                TicketDiscussionService discussion, TicketAccessPolicy access) {
        this.queries = queries;
        this.commands = commands;
        this.discussion = discussion;
        this.access = access;
    }

    @GetMapping
    public TicketPage list(@RequestParam(required = false) String q,
                           @RequestParam(required = false) TicketStatus status,
                           @RequestParam(required = false) Priority priority,
                           @RequestParam(required = false) Long requesterId,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "10") int size,
                           @RequestParam(defaultValue = "createdAt") String sort,
                           @AuthenticationPrincipal AppUserDetails me) {
        Long effectiveRequester = me.isClient() ? me.getId() : requesterId;
        int safeSize = Math.min(Math.max(size, 1), 50);
        return queries.search(new TicketFilter(q, status, priority, effectiveRequester), page, safeSize, sort);
    }

    @GetMapping("/{id}")
    public TicketDetail get(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        TicketDetail ticket = queries.findById(id);
        access.check(me, ticket);
        return ticket;
    }

    @PostMapping
    public ResponseEntity<CreatedResponse> create(@Valid @RequestBody TicketForm form,
                                                  @AuthenticationPrincipal AppUserDetails me) {
        if (me.isAgent()) {
            throw new AccessDeniedException("Les agents ne créent pas de tickets.");
        }
        if (me.isClient()) {
            form.setRequesterId(me.getId());
        } else if (form.getRequesterId() == null) {
            throw new IllegalArgumentException("requesterId est obligatoire");
        }
        Long id = commands.create(form);
        return ResponseEntity.created(URI.create("/api/tickets/" + id)).body(new CreatedResponse(id));
    }

    @PatchMapping("/{id}/status")
    public TicketDetail changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request,
                                     @AuthenticationPrincipal AppUserDetails me) {
        if (!me.isStaff()) {
            throw new AccessDeniedException("Réservé aux agents et administrateurs.");
        }
        commands.changeStatus(id, request.status());
        return queries.findById(id);
    }

    @GetMapping("/{id}/comments")
    public List<CommentLine> comments(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        access.check(me, queries.findById(id));
        return discussion.comments(id);
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<Void> addComment(@PathVariable Long id, @Valid @RequestBody CommentRequest request,
                                           @AuthenticationPrincipal AppUserDetails me) {
        access.check(me, queries.findById(id));
        discussion.addComment(id, me.getId(), request.content());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
