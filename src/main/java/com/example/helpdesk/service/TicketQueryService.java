package com.example.helpdesk.service;

import com.example.helpdesk.dto.TicketDetail;
import com.example.helpdesk.dto.TicketFilter;
import com.example.helpdesk.dto.TicketPage;
import com.example.helpdesk.dto.TicketStats;
import com.example.helpdesk.dto.TicketSummary;

import java.util.List;

/** ISP : interface de lecture uniquement. */
public interface TicketQueryService {
    List<TicketSummary> findAll();
    List<TicketSummary> findByRequester(Long requesterId);
    TicketPage search(TicketFilter filter, int page, int size, String sort);
    TicketDetail findById(Long id);
    TicketStats stats();
}
