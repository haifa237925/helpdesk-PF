package com.example.helpdesk.security;

import com.example.helpdesk.dto.TicketDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** SRP : règle "un client ne voit que ses propres tickets", utilisée par le web et l'API. */
@Component
public class TicketAccessPolicy {

    public void check(AppUserDetails me, Long requesterId) {
        if (me.isClient() && !me.getId().equals(requesterId)) {
            throw new AccessDeniedException("Accès refusé à ce ticket.");
        }
    }

    public void check(AppUserDetails me, TicketDetail ticket) {
        check(me, ticket.requesterId());
    }
}
