package com.example.helpdesk.service;

import com.example.helpdesk.domain.*;
import com.example.helpdesk.dto.TicketFilter;
import com.example.helpdesk.dto.TicketForm;
import com.example.helpdesk.dto.TicketPage;
import com.example.helpdesk.exception.InvalidTransitionException;
import com.example.helpdesk.exception.NotFoundException;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.repository.TicketRepository;
import com.example.helpdesk.service.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock TicketRepository tickets;
    @Mock AppUserRepository users;
    @Mock SlaCalculator sla;
    @Mock NotificationService notifier;
    @InjectMocks TicketServiceImpl service;

    @Captor ArgumentCaptor<Ticket> ticketCaptor;
    @Captor ArgumentCaptor<String> recipientCaptor;

    private AppUser client;
    private AppUser agent;

    @BeforeEach
    void setUp() {
        client = new AppUser("Alice", "alice@client.tn", Role.CLIENT);
        client.setId(1L);
        agent = new AppUser("Sarah", "sarah@helpdesk.local", Role.AGENT);
        agent.setId(2L);
    }

    private Ticket ticketWithStatus(TicketStatus status) {
        Ticket t = new Ticket();
        t.setId(10L);
        t.setTitle("Bug");
        t.setRequester(client);
        t.setPriority(Priority.MEDIUM);
        t.setStatus(status);
        return t;
    }

    @Test
    void create_savesTicketWithSlaDeadlineAndNotifiesRequester() {
        TicketForm form = new TicketForm();
        form.setTitle("Impossible de me connecter");
        form.setDescription("Erreur 500");
        form.setPriority(Priority.HIGH);
        form.setRequesterId(1L);
        when(users.findById(1L)).thenReturn(Optional.of(client));
        when(sla.deadlineFor(Priority.HIGH)).thenReturn(Duration.ofHours(8));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(42L);
            return t;
        });

        Long id = service.create(form);

        verify(tickets).save(ticketCaptor.capture());
        Ticket saved = ticketCaptor.getValue();
        assertThat(id).isEqualTo(42L);
        assertThat(saved.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(Duration.between(saved.getCreatedAt(), saved.getDueAt())).isEqualTo(Duration.ofHours(8));
        assertThat(saved.getHistory()).hasSize(1);
        verify(notifier).notify(recipientCaptor.capture(), anyString());
        assertThat(recipientCaptor.getValue()).isEqualTo("alice@client.tn");
    }

    @Test
    void create_failsWhenRequesterUnknown() {
        TicketForm form = new TicketForm();
        form.setRequesterId(99L);
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(form)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(tickets, notifier);
    }

    @Test
    void assign_movesOpenTicketToInProgress() {
        Ticket t = ticketWithStatus(TicketStatus.OPEN);
        when(tickets.findById(10L)).thenReturn(Optional.of(t));
        when(users.findById(2L)).thenReturn(Optional.of(agent));

        service.assign(10L, 2L);

        assertThat(t.getAssignee()).isSameAs(agent);
        assertThat(t.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(t.getHistory()).hasSize(2);
        verify(notifier).notify(eq("sarah@helpdesk.local"), anyString());
    }

    @Test
    void assign_rejectsNonAgent() {
        Ticket t = ticketWithStatus(TicketStatus.OPEN);
        when(tickets.findById(10L)).thenReturn(Optional.of(t));
        when(users.findById(1L)).thenReturn(Optional.of(client));

        assertThatThrownBy(() -> service.assign(10L, 1L)).isInstanceOf(IllegalArgumentException.class);
        verify(tickets, never()).save(any());
    }

    @Test
    void changeStatus_rejectsForbiddenTransition() {
        Ticket t = ticketWithStatus(TicketStatus.CLOSED);
        when(tickets.findById(10L)).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.changeStatus(10L, TicketStatus.OPEN))
                .isInstanceOf(InvalidTransitionException.class);
        verifyNoInteractions(notifier);
    }

    @Test
    void changeStatus_updatesStatusAndNotifies() {
        Ticket t = ticketWithStatus(TicketStatus.IN_PROGRESS);
        when(tickets.findById(10L)).thenReturn(Optional.of(t));

        service.changeStatus(10L, TicketStatus.RESOLVED);

        assertThat(t.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        verify(notifier).notify(eq("alice@client.tn"), contains("RESOLVED"));
    }

    @Test
    void search_returnsMappedPage() {
        Ticket t = ticketWithStatus(TicketStatus.OPEN);
        when(tickets.findAll(ArgumentMatchers.<Specification<Ticket>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(t), PageRequest.of(0, 8), 1));

        TicketPage page = service.search(new TicketFilter("bug", null, null, null), 0, 8, "title");

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).title()).isEqualTo("Bug");
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.hasNext()).isFalse();
    }
}
