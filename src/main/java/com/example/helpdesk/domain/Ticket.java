package com.example.helpdesk.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AppUser requester;

    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser assignee;

    private LocalDateTime createdAt;
    private LocalDateTime dueAt;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("occurredAt ASC, id ASC")
    private List<TicketHistory> history = new ArrayList<>();

    public void addHistory(String message) {
        history.add(new TicketHistory(this, message));
    }

    public boolean isOverdue(LocalDateTime now) {
        return status.isActive() && dueAt != null && dueAt.isBefore(now);
    }
}
