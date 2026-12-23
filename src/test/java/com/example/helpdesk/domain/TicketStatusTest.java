package com.example.helpdesk.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketStatusTest {

    @Test
    @DisplayName("OPEN peut passer en IN_PROGRESS mais pas directement en RESOLVED")
    void openTransitions() {
        assertThat(TicketStatus.OPEN.canMoveTo(TicketStatus.IN_PROGRESS)).isTrue();
        assertThat(TicketStatus.OPEN.canMoveTo(TicketStatus.RESOLVED)).isFalse();
    }

    @Test
    void closedIsFinal() {
        assertThat(TicketStatus.CLOSED.nextStatuses()).isEmpty();
        assertThat(TicketStatus.CLOSED.isActive()).isFalse();
    }

    @Test
    void resolvedCanBeReopenedOrClosed() {
        assertThat(TicketStatus.RESOLVED.nextStatuses())
                .containsExactlyInAnyOrder(TicketStatus.IN_PROGRESS, TicketStatus.CLOSED);
    }
}
