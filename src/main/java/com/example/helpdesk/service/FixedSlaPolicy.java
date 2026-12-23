package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;

import java.time.Duration;

public record FixedSlaPolicy(Priority priority, Duration deadline) implements SlaPolicy { }
