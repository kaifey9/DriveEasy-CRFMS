package com.driveeasy.crfms.reservation;

/**
 * Matches Assignment 2 State Machine (4.1 Booking: 6 states).
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    ACTIVE,
    LATE,
    COMPLETED,
    CANCELLED
}
