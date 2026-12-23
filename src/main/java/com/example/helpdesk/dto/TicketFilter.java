package com.example.helpdesk.dto;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.TicketStatus;

/** Critères de recherche (tous optionnels). */
public record TicketFilter(String q, TicketStatus status, Priority priority, Long requesterId) { }
