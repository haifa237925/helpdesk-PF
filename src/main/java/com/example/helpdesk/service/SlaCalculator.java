package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Spring injecte automatiquement TOUS les beans SlaPolicy. */
@Component
public class SlaCalculator {

    private final Map<Priority, Duration> deadlines = new EnumMap<>(Priority.class);

    public SlaCalculator(List<SlaPolicy> policies) {
        policies.forEach(p -> deadlines.put(p.priority(), p.deadline()));
    }

    public Duration deadlineFor(Priority priority) {
        Duration d = deadlines.get(priority);
        if (d == null) {
            throw new IllegalStateException("Aucun SLA défini pour " + priority);
        }
        return d;
    }
}
