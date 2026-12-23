package com.example.helpdesk.api;

import com.example.helpdesk.security.AppUserDetails;
import com.example.helpdesk.service.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Points d'accès utilisés par le front React. */
@RestController
@RequestMapping("/api")
public class FrontendRestController {

    private final PriorityAdvisor advisor;
    private final WorkloadService workload;
    private final TicketQueryService queries;
    private final TicketCommandService commands;

    public FrontendRestController(PriorityAdvisor advisor, WorkloadService workload,
                                  TicketQueryService queries, TicketCommandService commands) {
        this.advisor = advisor;
        this.workload = workload;
        this.queries = queries;
        this.commands = commands;
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal AppUserDetails me) {
        return Map.of("name", me.getFullName(), "role", me.getRole().name());
    }

    @GetMapping("/suggest-priority")
    public PriorityAdvisor.Suggestion suggest(@RequestParam(defaultValue = "") String text) {
        return advisor.suggest(text);
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(@AuthenticationPrincipal AppUserDetails me) {
        requireStaff(me);
        return Map.of("stats", queries.stats(), "loads", workload.loads());
    }

    @PostMapping("/tickets/{id}/auto-assign")
    public void autoAssign(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        requireStaff(me);
        commands.assign(id, workload.leastLoaded().agentId());
    }

    private void requireStaff(AppUserDetails me) {
        if (!me.isStaff()) {
            throw new AccessDeniedException("Réservé aux agents et administrateurs.");
        }
    }
}
