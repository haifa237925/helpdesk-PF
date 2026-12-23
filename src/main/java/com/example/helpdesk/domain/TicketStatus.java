package com.example.helpdesk.domain;

import java.util.EnumSet;
import java.util.Set;

/** Workflow d'un ticket : OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED. */
public enum TicketStatus {
    OPEN, IN_PROGRESS, RESOLVED, CLOSED;

    public Set<TicketStatus> nextStatuses() {
        return switch (this) {
            case OPEN        -> EnumSet.of(IN_PROGRESS, CLOSED);
            case IN_PROGRESS -> EnumSet.of(OPEN, RESOLVED);
            case RESOLVED    -> EnumSet.of(IN_PROGRESS, CLOSED);
            case CLOSED      -> EnumSet.noneOf(TicketStatus.class);
        };
    }

    public boolean canMoveTo(TicketStatus target) {
        return nextStatuses().contains(target);
    }

    public boolean isActive() {
        return this == OPEN || this == IN_PROGRESS;
    }
}
