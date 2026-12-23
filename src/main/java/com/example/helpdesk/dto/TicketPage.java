package com.example.helpdesk.dto;

import java.util.List;

/** Une page de résultats. */
public record TicketPage(List<TicketSummary> items, int page, int totalPages, long totalElements, int size) {
    public boolean hasPrevious() { return page > 0; }
    public boolean hasNext() { return page + 1 < totalPages; }
}
