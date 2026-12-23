package com.example.helpdesk.config;

import com.example.helpdesk.domain.Priority;
import com.example.helpdesk.service.FixedSlaPolicy;
import com.example.helpdesk.service.SlaPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class SlaConfig {
    @Bean SlaPolicy lowSla()      { return new FixedSlaPolicy(Priority.LOW, Duration.ofHours(72)); }
    @Bean SlaPolicy mediumSla()   { return new FixedSlaPolicy(Priority.MEDIUM, Duration.ofHours(24)); }
    @Bean SlaPolicy highSla()     { return new FixedSlaPolicy(Priority.HIGH, Duration.ofHours(8)); }
    @Bean SlaPolicy criticalSla() { return new FixedSlaPolicy(Priority.CRITICAL, Duration.ofHours(2)); }
}
