package com.example.helpdesk.service.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Simule un envoi d'email lent (I/O bloquante) : cas idéal pour les virtual threads. */
@Slf4j
@Component("email")
public class EmailNotificationService implements NotificationService {
    @Override
    public void notify(String recipient, String message) {
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        log.info("[EMAIL] to={} body={}", recipient, message);
    }
}
