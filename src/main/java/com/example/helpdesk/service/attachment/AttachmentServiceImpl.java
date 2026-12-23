package com.example.helpdesk.service.attachment;

import com.example.helpdesk.domain.AppUser;
import com.example.helpdesk.domain.Attachment;
import com.example.helpdesk.domain.Ticket;
import com.example.helpdesk.domain.TicketEvent.AttachmentAdded;
import com.example.helpdesk.domain.TicketEventDescriber;
import com.example.helpdesk.dto.AttachmentLine;
import com.example.helpdesk.exception.NotFoundException;
import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.repository.AttachmentRepository;
import com.example.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AttachmentServiceImpl implements AttachmentService {

    static final long MAX_SIZE = 5L * 1024 * 1024;
    static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "pdf", "txt", "log", "csv");

    private final AttachmentRepository attachments;
    private final TicketRepository tickets;
    private final AppUserRepository users;
    private final AttachmentStorage storage;

    public AttachmentServiceImpl(AttachmentRepository attachments, TicketRepository tickets,
                                 AppUserRepository users, AttachmentStorage storage) {
        this.attachments = attachments;
        this.tickets = tickets;
        this.users = users;
        this.storage = storage;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttachmentLine> list(Long ticketId) {
        return attachments.findByTicketIdOrderByUploadedAtAsc(ticketId).stream()
                .map(a -> new AttachmentLine(a.getId(), a.getOriginalName(), a.getSizeBytes(),
                        a.getUploadedBy().getFullName(), a.getUploadedAt()))
                .toList();
    }

    @Override
    @Transactional
    public void store(Long ticketId, MultipartFile file, Long uploaderId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Aucun fichier sélectionné.");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("Fichier trop volumineux (5 Mo maximum).");
        }
        String name = sanitize(file.getOriginalFilename());
        String extension = name.contains(".")
                ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Type de fichier non autorisé. Autorisés : "
                    + String.join(", ", ALLOWED_EXTENSIONS));
        }
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket introuvable : " + ticketId));
        AppUser uploader = users.findById(uploaderId)
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable : " + uploaderId));

        String storedName = storage.save(file);
        attachments.save(new Attachment(ticket, uploader, name, storedName, file.getContentType(), file.getSize()));
        ticket.addHistory(TicketEventDescriber.describe(new AttachmentAdded(name)));
        tickets.save(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public AttachmentContent load(Long attachmentId) {
        Attachment a = attachments.findById(attachmentId)
                .orElseThrow(() -> new NotFoundException("Pièce jointe introuvable : " + attachmentId));
        return new AttachmentContent(a.getTicket().getId(), a.getOriginalName(), a.getContentType(),
                storage.load(a.getStoredName()));
    }

    /** Garde uniquement le nom du fichier (pas de chemin) et remplace les caractères douteux. */
    static String sanitize(String originalName) {
        String name = originalName == null ? "fichier" : originalName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^\\p{L}\\p{N}._ -]", "_").trim();
        return name.isEmpty() ? "fichier" : name;
    }
}
