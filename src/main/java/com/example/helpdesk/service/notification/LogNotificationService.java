package com.example.helpdesk.service.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component("log")
public class LogNotificationService implements NotificationService {
    @Override
    public void notify(String recipient, String message) {
        log.info("[NOTIF] -> {} : {}", recipient, message);
    }
}
