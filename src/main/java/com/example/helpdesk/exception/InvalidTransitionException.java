package com.example.helpdesk.exception;

import com.example.helpdesk.domain.TicketStatus;

public class InvalidTransitionException extends RuntimeException {
    public InvalidTransitionException(TicketStatus from, TicketStatus to) {
        super("Transition interdite : " + from + " → " + to);
    }
}
