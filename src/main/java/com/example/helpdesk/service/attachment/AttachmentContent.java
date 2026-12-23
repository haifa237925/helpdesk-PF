package com.example.helpdesk.service.attachment;

import org.springframework.core.io.Resource;

public record AttachmentContent(Long ticketId, String fileName, String contentType, Resource resource) { }
