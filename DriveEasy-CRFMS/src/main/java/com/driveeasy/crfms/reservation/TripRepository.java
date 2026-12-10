package com.driveeasy.crfms.reservation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {
    List<Trip> findByDriverIdOrderByUpdatedAtDesc(Long driverId);
    Optional<Trip> findByBookingId(Long bookingId);
}
