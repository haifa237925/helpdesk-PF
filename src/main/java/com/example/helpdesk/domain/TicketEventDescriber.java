package com.example.helpdesk.domain;

import com.example.helpdesk.domain.TicketEvent.*;

/** Transforme un événement en phrase d'historique grâce aux record patterns. */
public final class TicketEventDescriber {

    private TicketEventDescriber() { }

    public static String describe(TicketEvent event) {
        return switch (event) {
            case Created(String title, Priority priority) ->
                    "Ticket créé « " + title + " » (priorité " + priority + ")";
            case Assigned(UserRef(Long id, String name)) ->      // nested record pattern
                    "Assigné à " + name + " (#" + id + ")";
            case StatusChanged(TicketStatus from, TicketStatus to) ->
                    "Statut : " + from + " → " + to;
            case Escalated(Priority from, Priority to) ->
                    "Priorité : " + from + " → " + to;
            case Commented(UserRef(Long id, String name)) ->
                    "Commentaire de " + name;
            case AttachmentAdded(String fileName) ->
                    "Pièce jointe ajoutée : " + fileName;
        };
    }
}
