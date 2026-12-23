package com.example.helpdesk.dto;

import com.example.helpdesk.domain.Role;

import java.time.LocalDateTime;

public record CommentLine(String authorName, Role authorRole, LocalDateTime at, String content) { }
