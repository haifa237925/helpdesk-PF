package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.TicketStatus;
import com.example.helpdesk.dto.TicketForm;

/** ISP : interface d'écriture uniquement. */
public interface TicketCommandService {
    Long create(TicketForm form);
    void assign(Long ticketId, Long agentId);
    void changeStatus(Long ticketId, TicketStatus newStatus);
    void escalate(Long ticketId, Priority newPriority);
}
