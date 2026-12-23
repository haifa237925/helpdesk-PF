package com.example.helpdesk.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter @NoArgsConstructor
public class TicketHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ticket ticket;

    @Column(nullable = false, length = 500)
    private String message;

    private LocalDateTime occurredAt = LocalDateTime.now();

    public TicketHistory(Ticket ticket, String message) {
        this.ticket = ticket;
        this.message = message;
    }
}
