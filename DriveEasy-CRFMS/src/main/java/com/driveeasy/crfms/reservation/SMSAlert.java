package com.driveeasy.crfms.reservation;

import com.driveeasy.crfms.accounts.User;
import org.springframework.stereotype.Service;

/**
 * High-Cohesion class from Assignment 3 (Task 8): SMSAlert.
 * Persists in-app notifications (and simulates SMS dispatch).
 */
@Service
public class SMSAlert implements NotificationChannel {

    private final NotificationRepository notificationRepository;

    public SMSAlert(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Notification sendAlert(User recipient, String type, String message) {
        Notification n = new Notification();
        n.setUser(recipient);
        n.setType(type);
        n.setMessage(message);
        return notificationRepository.save(n);
    }
}
