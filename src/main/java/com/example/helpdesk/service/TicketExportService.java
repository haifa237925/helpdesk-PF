package com.example.helpdesk.service;

import com.example.helpdesk.dto.TicketSummary;
import org.springframework.stereotype.Service;

/** SRP : l'export CSV n'a rien à faire dans TicketServiceImpl. */
@Service
public class TicketExportService {

    private final TicketQueryService queries;

    public TicketExportService(TicketQueryService queries) {
        this.queries = queries;
    }

    public String exportCsv() {
        StringBuilder sb = new StringBuilder("id;titre;priorite;statut;demandeur;agent;echeance\n");
        for (TicketSummary t : queries.findAll()) {
            sb.append(t.id()).append(';')
              .append(escape(t.title())).append(';')
              .append(t.priority()).append(';')
              .append(t.status()).append(';')
              .append(escape(t.requesterName())).append(';')
              .append(t.assigneeName() == null ? "" : escape(t.assigneeName())).append(';')
              .append(t.dueAt() == null ? "" : t.dueAt()).append('\n');
        }
        return sb.toString();
    }

    private String escape(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
