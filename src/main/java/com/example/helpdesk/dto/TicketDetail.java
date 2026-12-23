package com.example.helpdesk.dto;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.TicketStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record TicketDetail(Long id, Long requesterId, String title, String description, Priority priority,
                           TicketStatus status, String requesterName, String assigneeName,
                           LocalDateTime createdAt, LocalDateTime dueAt, boolean overdue,
                           List<HistoryLine> history, Set<TicketStatus> nextStatuses) { }
