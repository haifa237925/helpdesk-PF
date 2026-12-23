package com.example.helpdesk.dto;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.TicketStatus;

import java.time.LocalDateTime;

/** DTO immuable pour la liste des tickets. */
public record TicketSummary(Long id, String title, Priority priority, TicketStatus status,
                            String requesterName, String assigneeName,
                            LocalDateTime createdAt, LocalDateTime dueAt, boolean overdue) { }
