package com.example.helpdesk.service.notification;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Decorator : exécute n'importe quel NotificationService dans un virtual thread (Java 21),
 * sans bloquer la requête HTTP. Un thread virtuel par tâche.
 */
@Slf4j
@Component("virtual")
public class VirtualThreadNotificationService implements NotificationService {

    private final NotificationService delegate;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public VirtualThreadNotificationService(@Qualifier("email") NotificationService delegate) {
        this.delegate = delegate;
    }

    @Override
    public void notify(String recipient, String message) {
        executor.submit(() -> {
            try {
                delegate.notify(recipient, message);
            } catch (RuntimeException e) {
                log.warn("Notification échouée pour {}", recipient, e);
            }
        });
    }

    @PreDestroy
    public void shutdown() {
        executor.close();
    }
}
