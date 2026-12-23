package com.example.helpdesk.service.attachment;

import com.example.helpdesk.dto.AttachmentLine;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface AttachmentService {
    List<AttachmentLine> list(Long ticketId);
    void store(Long ticketId, MultipartFile file, Long uploaderId) throws IOException;
    AttachmentContent load(Long attachmentId);
}
