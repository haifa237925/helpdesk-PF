package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;

import java.time.Duration;

/** OCP : une nouvelle priorité = un nouveau bean SlaPolicy, sans modifier SlaCalculator. */
public interface SlaPolicy {
    Priority priority();
    Duration deadline();
}
