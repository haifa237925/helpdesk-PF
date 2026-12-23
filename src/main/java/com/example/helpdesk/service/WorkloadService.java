package com.example.helpdesk.service;

import com.example.helpdesk.domain.Role;
import com.example.helpdesk.domain.TicketStatus;
import com.example.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Charge de travail des agents (tickets ouverts ou en cours). */
@Service
public class WorkloadService {

    public record AgentLoad(Long agentId, String name, long active) { }

    private final UserService users;
    private final TicketRepository tickets;

    public WorkloadService(UserService users, TicketRepository tickets) {
        this.users = users;
        this.tickets = tickets;
    }

    public List<AgentLoad> loads() {
        List<TicketStatus> active = Arrays.stream(TicketStatus.values()).filter(TicketStatus::isActive).toList();
        return users.findByRole(Role.AGENT).stream()
                .map(a -> new AgentLoad(a.getId(), a.getFullName(),
                        tickets.countByAssigneeIdAndStatusIn(a.getId(), active)))
                .sorted(Comparator.comparingLong(AgentLoad::active).thenComparing(AgentLoad::agentId))
                .toList();
    }

    public AgentLoad leastLoaded() {
        return loads().stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Aucun agent disponible."));
    }
}
