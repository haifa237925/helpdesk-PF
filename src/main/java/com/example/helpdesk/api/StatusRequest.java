package com.example.helpdesk.api;

import com.example.helpdesk.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull TicketStatus status) { }
