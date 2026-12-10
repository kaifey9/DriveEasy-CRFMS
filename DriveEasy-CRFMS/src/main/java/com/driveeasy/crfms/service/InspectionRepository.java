package com.driveeasy.crfms.service;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {
    List<Inspection> findByBookingId(Long bookingId);
    Optional<Inspection> findByBookingIdAndInspectionType(Long bookingId, String inspectionType);
}
