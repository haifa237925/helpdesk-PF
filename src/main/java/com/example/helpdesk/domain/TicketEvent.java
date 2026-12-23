package com.example.helpdesk.domain;

/**
 * Événements du cycle de vie d'un ticket.
 * Java 21 : sealed interface + records. Le compilateur connaît tous les cas,
 * donc un switch sans "default" est vérifié exhaustif.
 */
public sealed interface TicketEvent {

    record Created(String title, Priority priority) implements TicketEvent { }

    record Assigned(UserRef agent) implements TicketEvent { }

    record StatusChanged(TicketStatus from, TicketStatus to) implements TicketEvent { }

    record Escalated(Priority from, Priority to) implements TicketEvent { }

    record Commented(UserRef author) implements TicketEvent { }

    record AttachmentAdded(String fileName) implements TicketEvent { }

    /** Record imbriqué dans Assigned : sert aux nested record patterns. */
    record UserRef(Long id, String name) { }
}
