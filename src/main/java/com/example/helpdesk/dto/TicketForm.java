package com.example.helpdesk.dto;

import com.example.helpdesk.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Objet de formulaire (th:object) avec Bean Validation. */
@Data
public class TicketForm {
    @NotBlank(message = "Le titre est obligatoire")
    @Size(min = 5, max = 120, message = "Le titre doit contenir entre 5 et 120 caractères")
    private String title;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 2000, message = "2000 caractères maximum")
    private String description;

    @NotNull(message = "Choisissez une priorité")
    private Priority priority = Priority.MEDIUM;

    /** Obligatoire pour agent/admin (contrôlé dans le contrôleur) ; imposé pour un client. */
    private Long requesterId;
}
