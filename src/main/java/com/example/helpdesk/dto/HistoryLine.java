package com.example.helpdesk.dto;

import java.time.LocalDateTime;

public record HistoryLine(LocalDateTime at, String message) { }
