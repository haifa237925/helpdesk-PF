package com.example.helpdesk.web;

import com.example.helpdesk.domain.Role;
import com.example.helpdesk.dto.TicketSummary;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.security.AppUserDetails;
import com.example.helpdesk.service.TicketQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests d'intégration : contexte Spring complet + sécurité + H2 + Thymeleaf. */
@SpringBootTest(properties = "app.upload-dir=target/test-uploads")
class TicketWebTest {

    @Autowired WebApplicationContext context;
    @Autowired AppUserRepository users;
    @Autowired TicketQueryService queries;

    MockMvc mvc;
    AppUserDetails admin;
    AppUserDetails agent;
    AppUserDetails alice;
    AppUserDetails karim;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        admin = details("admin@helpdesk.local");
        agent = details("sarah@helpdesk.local");
        alice = details("alice@client.tn");
        karim = details("karim@client.tn");
    }

    private AppUserDetails details(String email) {
        return users.findAll().stream().filter(u -> u.getEmail().equals(email))
                .findFirst().map(AppUserDetails::new).orElseThrow();
    }

    private Long ticketId(String title) {
        return queries.findAll().stream().filter(t -> t.title().equals(title))
                .map(TicketSummary::id).findFirst().orElseThrow();
    }

    private String body(org.springframework.test.web.servlet.MvcResult r) throws Exception {
        return r.getResponse().getContentAsString();
    }

    // ───────────── Sécurité ─────────────

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/tickets")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
    }

    @Test
    void clientCannotOpenDashboardOrExport() throws Exception {
        mvc.perform(get("/dashboard").with(user(alice))).andExpect(status().isForbidden());
        mvc.perform(get("/tickets/export").with(user(alice))).andExpect(status().isForbidden());
    }

    @Test
    void onlyAdminCanManageUsers() throws Exception {
        mvc.perform(get("/users").with(user(admin))).andExpect(status().isOk());
        mvc.perform(get("/users").with(user(agent))).andExpect(status().isForbidden());
    }

    @Test
    void clientCannotOpenSomeoneElsesTicket() throws Exception {
        Long aliceTicket = ticketId("Impossible de se connecter");
        mvc.perform(get("/tickets/" + aliceTicket).with(user(karim))).andExpect(status().isForbidden());
        mvc.perform(get("/tickets/" + aliceTicket).with(user(alice))).andExpect(status().isOk());
    }

    // ───────────── Liste, recherche, pagination ─────────────

    @Test
    void adminSeesAllTickets() throws Exception {
        mvc.perform(get("/tickets").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/list"))
                .andExpect(result -> assertThat(body(result))
                        .contains("Impossible de se connecter").contains("Facture en double"));
    }

    @Test
    void clientSeesOnlyOwnTickets() throws Exception {
        mvc.perform(get("/tickets").with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(body(result))
                        .contains("Impossible de se connecter").doesNotContain("Facture en double"));
    }

    @Test
    void keywordSearchFiltersResults() throws Exception {
        mvc.perform(get("/tickets").param("q", "facture").with(user(admin)))
                .andExpect(result -> assertThat(body(result))
                        .contains("Facture en double").doesNotContain("Impossible de se connecter"));
    }

    @Test
    void statusFilterWorks() throws Exception {
        mvc.perform(get("/tickets").param("status", "CLOSED").with(user(admin)))
                .andExpect(result -> assertThat(body(result))
                        .contains("Question sur mon abonnement").doesNotContain("Facture en double"));
    }

    // ───────────── Création de tickets ─────────────

    @Test
    void invalidFormShowsValidationErrors() throws Exception {
        mvc.perform(post("/tickets").param("title", "ab").param("description", "").with(user(admin)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/form"))
                .andExpect(model().attributeHasFieldErrors("ticketForm", "title", "description", "requesterId"))
                .andExpect(result -> assertThat(body(result)).contains("is-invalid"));
    }

    @Test
    void adminCreatesTicketForAClient() throws Exception {
        mvc.perform(post("/tickets")
                        .param("title", "Nouveau problème réseau")
                        .param("description", "Le VPN ne répond plus")
                        .param("priority", "HIGH")
                        .param("requesterId", String.valueOf(karim.getId()))
                        .with(user(admin)).with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void clientTicketIsAlwaysCreatedForHimself() throws Exception {
        mvc.perform(post("/tickets")
                        .param("title", "Problème de livraison")
                        .param("description", "Colis non reçu")
                        .param("priority", "MEDIUM")
                        .param("requesterId", String.valueOf(karim.getId()))   // tentative de triche
                        .with(user(alice)).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(queries.findByRequester(alice.getId()))
                .anyMatch(t -> t.title().equals("Problème de livraison"));
        assertThat(queries.findByRequester(karim.getId()))
                .noneMatch(t -> t.title().equals("Problème de livraison"));
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/tickets").param("title", "Sans jeton CSRF").with(user(admin)))
                .andExpect(status().isForbidden());
    }

    // ───────────── Détail, commentaires, pièces jointes ─────────────

    @Test
    void detailPageShowsCommentsFromSeedData() throws Exception {
        Long id = ticketId("Impossible de se connecter");
        mvc.perform(get("/tickets/" + id).with(user(agent)))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/detail"))
                .andExpect(result -> assertThat(body(result)).contains("correctif"));
    }

    @Test
    void unknownTicketReturns404() throws Exception {
        mvc.perform(get("/tickets/99999").with(user(admin))).andExpect(status().isNotFound());
    }

    @Test
    void userCanAddComment() throws Exception {
        Long id = ticketId("Facture en double");
        mvc.perform(post("/tickets/" + id + "/comments").param("content", "Merci de me répondre vite")
                        .with(user(karim)).with(csrf()))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/tickets/" + id).with(user(admin)))
                .andExpect(result -> assertThat(body(result)).contains("Merci de me répondre vite"));
    }

    @Test
    void userCanUploadAllowedAttachment() throws Exception {
        Long id = ticketId("Facture en double");
        MockMultipartFile file = new MockMultipartFile("file", "releve.txt", "text/plain", "contenu".getBytes());

        mvc.perform(multipart("/tickets/" + id + "/attachments").file(file).with(user(karim)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("success"));

        mvc.perform(get("/tickets/" + id).with(user(karim)))
                .andExpect(result -> assertThat(body(result)).contains("releve.txt"));
    }

    @Test
    void forbiddenAttachmentTypeIsRejected() throws Exception {
        Long id = ticketId("Facture en double");
        MockMultipartFile file = new MockMultipartFile("file", "virus.exe", "application/octet-stream", "x".getBytes());

        mvc.perform(multipart("/tickets/" + id + "/attachments").file(file).with(user(karim)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void csvExportWorksForStaff() throws Exception {
        mvc.perform(get("/tickets/export").with(user(agent)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=tickets.csv"));
    }

    // ───────────── API REST ─────────────

    @Test
    void apiRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void apiListsTicketsAsJson() throws Exception {
        mvc.perform(get("/api/tickets").with(httpBasic("sarah@helpdesk.local", "password123")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(result -> assertThat(body(result)).contains("Impossible de se connecter"));
    }

    @Test
    void apiRejectsWrongPassword() throws Exception {
        mvc.perform(get("/api/tickets").with(httpBasic("sarah@helpdesk.local", "mauvais")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiTicketLifecycle() throws Exception {
        var alice = httpBasic("alice@client.tn", "password123");
        var sarah = httpBasic("sarah@helpdesk.local", "password123");

        mvc.perform(post("/api/tickets").with(alice).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Panne de connexion API\",\"description\":\"test\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated());
        Long id = ticketId("Panne de connexion API");

        // données invalides -> 400
        mvc.perform(post("/api/tickets").with(alice).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ab\",\"description\":\"\"}"))
                .andExpect(status().isBadRequest());

        // un client ne change pas les statuts -> 403
        mvc.perform(patch("/api/tickets/" + id + "/status").with(alice).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());

        // transition interdite OPEN -> RESOLVED -> 409
        mvc.perform(patch("/api/tickets/" + id + "/status").with(sarah).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isConflict());

        // transition autorisée OPEN -> IN_PROGRESS -> 200
        mvc.perform(patch("/api/tickets/" + id + "/status").with(sarah).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        // ticket inexistant -> 404 JSON
        mvc.perform(get("/api/tickets/99999").with(sarah)).andExpect(status().isNotFound());
    }
}
