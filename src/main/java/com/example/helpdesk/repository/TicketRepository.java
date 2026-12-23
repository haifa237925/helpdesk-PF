package com.example.helpdesk.repository;

import com.example.helpdesk.domain.Ticket;
import com.example.helpdesk.domain.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {
    List<Ticket> findAllByOrderByCreatedAtDesc();
    List<Ticket> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    long countByStatus(TicketStatus status);
    long countByAssigneeIdAndStatusIn(Long assigneeId, java.util.Collection<TicketStatus> statuses);
}
