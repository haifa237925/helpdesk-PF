package com.example.helpdesk.dto;

public record TicketStats(long open, long inProgress, long resolved, long closed, long overdue) {
    public long total() { return open + inProgress + resolved + closed; }
}
