package com.example.helpdesk.service;

import com.example.helpdesk.dto.CommentLine;

import java.util.List;

public interface TicketDiscussionService {
    List<CommentLine> comments(Long ticketId);
    void addComment(Long ticketId, Long authorId, String content);
}
