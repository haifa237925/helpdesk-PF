package com.example.helpdesk.service;

import com.example.helpdesk.domain.Ticket;
import com.example.helpdesk.dto.HistoryLine;
import com.example.helpdesk.dto.TicketDetail;
import com.example.helpdesk.dto.TicketSummary;

import java.time.LocalDateTime;

/** SRP : uniquement la conversion entité -> DTO. */
final class TicketMapper {

    private TicketMapper() { }

    static TicketSummary toSummary(Ticket t, LocalDateTime now) {
        return new TicketSummary(t.getId(), t.getTitle(), t.getPriority(), t.getStatus(),
                t.getRequester().getFullName(),
                t.getAssignee() == null ? null : t.getAssignee().getFullName(),
                t.getCreatedAt(), t.getDueAt(), t.isOverdue(now));
    }

    static TicketDetail toDetail(Ticket t, LocalDateTime now) {
        return new TicketDetail(t.getId(), t.getRequester().getId(), t.getTitle(), t.getDescription(), t.getPriority(), t.getStatus(),
                t.getRequester().getFullName(),
                t.getAssignee() == null ? null : t.getAssignee().getFullName(),
                t.getCreatedAt(), t.getDueAt(), t.isOverdue(now),
                t.getHistory().stream().map(h -> new HistoryLine(h.getOccurredAt(), h.getMessage())).toList(),
                t.getStatus().nextStatuses());
    }
}
