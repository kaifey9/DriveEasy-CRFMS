package com.driveeasy.crfms.reservation;

import com.driveeasy.crfms.accounts.User;

/**
 * Dependency Inversion & Interface Segregation: High-level services depend on NotificationChannel.
 */
public interface NotificationChannel {
    Notification sendAlert(User recipient, String type, String message);
}
