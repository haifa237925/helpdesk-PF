package com.example.helpdesk.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_attachment")
@Getter @NoArgsConstructor
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AppUser uploadedBy;

    @Column(nullable = false)
    private String originalName;

    /** Nom réel sur le disque (UUID) : le nom donné par l'utilisateur n'est jamais utilisé comme chemin. */
    @Column(nullable = false)
    private String storedName;

    private String contentType;
    private long sizeBytes;
    private LocalDateTime uploadedAt = LocalDateTime.now();

    public Attachment(Ticket ticket, AppUser uploadedBy, String originalName, String storedName,
                      String contentType, long sizeBytes) {
        this.ticket = ticket;
        this.uploadedBy = uploadedBy;
        this.originalName = originalName;
        this.storedName = storedName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
    }
}
