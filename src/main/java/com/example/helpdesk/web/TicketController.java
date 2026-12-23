package com.example.helpdesk.web;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.domain.Role;
import com.example.helpdesk.domain.TicketStatus;
import com.example.helpdesk.dto.TicketDetail;
import com.example.helpdesk.dto.TicketFilter;
import com.example.helpdesk.dto.TicketForm;
import com.example.helpdesk.exception.InvalidTransitionException;
import com.example.helpdesk.security.AppUserDetails;
import com.example.helpdesk.security.TicketAccessPolicy;
import com.example.helpdesk.service.TicketCommandService;
import com.example.helpdesk.service.TicketDiscussionService;
import com.example.helpdesk.service.TicketExportService;
import com.example.helpdesk.service.TicketQueryService;
import com.example.helpdesk.service.UserService;
import com.example.helpdesk.service.PriorityAdvisor;
import com.example.helpdesk.service.WorkloadService;
import com.example.helpdesk.dto.TicketSummary;
import com.example.helpdesk.service.attachment.AttachmentContent;
import com.example.helpdesk.service.attachment.AttachmentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class TicketController {

    private static final int PAGE_SIZE = 8;

    private final TicketQueryService queries;
    private final TicketCommandService commands;
    private final TicketDiscussionService discussion;
    private final AttachmentService attachments;
    private final UserService users;
    private final TicketExportService exportService;
    private final TicketAccessPolicy access;
    private final PriorityAdvisor advisor;
    private final WorkloadService workload;

    public TicketController(TicketQueryService queries, TicketCommandService commands,
                            TicketDiscussionService discussion, AttachmentService attachments,
                            UserService users, TicketExportService exportService,
                            TicketAccessPolicy access,
                            PriorityAdvisor advisor, WorkloadService workload) {
        this.queries = queries;
        this.commands = commands;
        this.discussion = discussion;
        this.attachments = attachments;
        this.users = users;
        this.exportService = exportService;
        this.access = access;
        this.advisor = advisor;
        this.workload = workload;
    }

    @GetMapping("/")
    public String root(@AuthenticationPrincipal AppUserDetails me) {
        return me != null && me.isStaff() ? "redirect:/dashboard" : "redirect:/tickets";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", queries.stats());
        List<TicketSummary> all = queries.findAll();
        List<TicketSummary> active = all.stream().filter(t -> t.status().isActive()).toList();
        long late = active.stream().filter(TicketSummary::overdue).count();
        Map<Priority, Long> byPriority = active.stream()
                .collect(Collectors.groupingBy(TicketSummary::priority, Collectors.counting()));
        model.addAttribute("slaRate", active.isEmpty() ? 100 : Math.round(100.0 * (active.size() - late) / active.size()));
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("byPriority", Arrays.stream(Priority.values())
                .collect(Collectors.toMap(Function.identity(), p -> byPriority.getOrDefault(p, 0L))));
        model.addAttribute("activeCount", active.size());
        model.addAttribute("loads", workload.loads());
        model.addAttribute("lateTickets", active.stream().filter(TicketSummary::overdue).toList());
        return "dashboard";
    }

    @GetMapping("/tickets")
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) TicketStatus status,
                       @RequestParam(required = false) Priority priority,
                       @RequestParam(required = false) Long requesterId,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "createdAt") String sort,
                       @AuthenticationPrincipal AppUserDetails me,
                       Model model) {
        Long effectiveRequester = me.isClient() ? me.getId() : requesterId;   // un client ne voit que ses tickets
        model.addAttribute("result", queries.search(new TicketFilter(q, status, priority, effectiveRequester), page, PAGE_SIZE, sort));
        model.addAttribute("clients", users.findByRole(Role.CLIENT));
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("priority", priority);
        model.addAttribute("selectedRequester", requesterId);
        model.addAttribute("sort", sort);
        return "tickets/list";
    }

    @GetMapping("/tickets/new")
    public String newForm(@AuthenticationPrincipal AppUserDetails me, Model model) {
        TicketForm form = new TicketForm();
        if (me.isClient()) {
            form.setRequesterId(me.getId());
        }
        model.addAttribute("ticketForm", form);
        fillFormModel(model);
        return "tickets/form";
    }

    @PostMapping("/tickets")
    public String create(@Valid @ModelAttribute("ticketForm") TicketForm form, BindingResult result,
                         @AuthenticationPrincipal AppUserDetails me,
                         Model model, RedirectAttributes ra) {
        if (me.isClient()) {
            form.setRequesterId(me.getId());                // jamais confiance au formulaire pour un client
        } else if (form.getRequesterId() == null) {
            result.rejectValue("requesterId", "required", "Choisissez le client demandeur");
        }
        if (result.hasErrors()) {
            fillFormModel(model);
            return "tickets/form";
        }
        Long id = commands.create(form);
        ra.addFlashAttribute("success", "Ticket #" + id + " créé.");
        return "redirect:/tickets/" + id;
    }

    @GetMapping("/tickets/{id}")
    public String detail(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        TicketDetail ticket = queries.findById(id);
        access.check(me, ticket);
        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", discussion.comments(id));
        model.addAttribute("attachments", attachments.list(id));
        model.addAttribute("agents", users.findByRole(Role.AGENT));
        model.addAttribute("priorities", Priority.values());
        return "tickets/detail";
    }

    @PostMapping("/tickets/{id}/assign")
    public String assign(@PathVariable Long id, @RequestParam Long agentId, RedirectAttributes ra) {
        try {
            commands.assign(id, agentId);
            ra.addFlashAttribute("success", "Ticket assigné.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/auto-assign")
    public String autoAssign(@PathVariable Long id, RedirectAttributes ra) {
        try {
            WorkloadService.AgentLoad agent = workload.leastLoaded();
            commands.assign(id, agent.agentId());
            ra.addFlashAttribute("success", "Ticket assigné automatiquement à " + agent.name()
                    + " (" + agent.active() + " ticket(s) actif(s) avant).");
        } catch (IllegalArgumentException | InvalidTransitionException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @GetMapping("/tickets/suggest-priority")
    @ResponseBody
    public PriorityAdvisor.Suggestion suggestPriority(@RequestParam(defaultValue = "") String text) {
        return advisor.suggest(text);
    }

    @PostMapping("/tickets/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam TicketStatus status, RedirectAttributes ra) {
        try {
            commands.changeStatus(id, status);
            ra.addFlashAttribute("success", "Statut mis à jour.");
        } catch (InvalidTransitionException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/escalate")
    public String escalate(@PathVariable Long id, @RequestParam Priority priority, RedirectAttributes ra) {
        commands.escalate(id, priority);
        ra.addFlashAttribute("success", "Priorité mise à jour.");
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/comments")
    public String addComment(@PathVariable Long id, @RequestParam String content,
                             @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        access.check(me, queries.findById(id));
        try {
            discussion.addComment(id, me.getId(), content);
            ra.addFlashAttribute("success", "Commentaire ajouté.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/attachments")
    public String upload(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                         @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        access.check(me, queries.findById(id));
        try {
            attachments.store(id, file, me.getId());
            ra.addFlashAttribute("success", "Pièce jointe ajoutée.");
        } catch (IllegalArgumentException | IOException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @GetMapping("/attachments/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        AttachmentContent content = attachments.load(id);
        access.check(me, queries.findById(content.ticketId()));
        MediaType type;
        try {
            type = content.contentType() == null ? MediaType.APPLICATION_OCTET_STREAM
                    : MediaType.parseMediaType(content.contentType());
        } catch (IllegalArgumentException e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,           // toujours en téléchargement, jamais affiché dans la page
                        ContentDisposition.attachment().filename(content.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(content.resource());
    }

    @GetMapping("/tickets/export")
    public ResponseEntity<byte[]> export() {
        byte[] body = exportService.exportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=tickets.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    private void fillFormModel(Model model) {
        model.addAttribute("clients", users.findByRole(Role.CLIENT));
        model.addAttribute("priorities", Priority.values());
    }
}
