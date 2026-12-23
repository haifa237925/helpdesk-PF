package com.example.helpdesk.dto;

import java.time.LocalDateTime;

public record AttachmentLine(Long id, String fileName, long sizeBytes, String uploadedBy, LocalDateTime at) { }
