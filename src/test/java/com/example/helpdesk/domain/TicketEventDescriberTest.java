package com.example.helpdesk.domain;

import com.example.helpdesk.domain.TicketEvent.*;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketEventDescriberTest {

    @Test
    void describesCreatedEvent() {
        String text = TicketEventDescriber.describe(new Created("Bug login", Priority.HIGH));
        assertThat(text).contains("Bug login").contains("HIGH");
    }

    @Test
    void describesAssignedEventWithNestedRecordPattern() {
        String text = TicketEventDescriber.describe(new Assigned(new UserRef(7L, "Sarah")));
        assertThat(text).isEqualTo("Assigné à Sarah (#7)");
    }

    @Test
    void describesStatusChange() {
        String text = TicketEventDescriber.describe(new StatusChanged(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));
        assertThat(text).isEqualTo("Statut : OPEN → IN_PROGRESS");
    }

    @Test
    void describesEscalation() {
        String text = TicketEventDescriber.describe(new Escalated(Priority.LOW, Priority.CRITICAL));
        assertThat(text).isEqualTo("Priorité : LOW → CRITICAL");
    }

    @Test
    void describesCommentAndAttachment() {
        assertThat(TicketEventDescriber.describe(new Commented(new UserRef(3L, "Alice"))))
                .isEqualTo("Commentaire de Alice");
        assertThat(TicketEventDescriber.describe(new AttachmentAdded("log.txt")))
                .isEqualTo("Pièce jointe ajoutée : log.txt");
    }
}
