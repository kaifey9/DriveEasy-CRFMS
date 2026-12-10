package com.driveeasy.crfms.reservation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findByStatus(BookingStatus status);
    List<Booking> findAllByOrderByCreatedAtDesc();

    /**
     * Prevents double booking: checks if any active/confirmed/pending booking overlaps the requested dates.
     */
    @Query("SELECT COUNT(b) > 0 FROM Booking b WHERE b.vehicle.id = :vehicleId " +
           "AND b.status IN ('PENDING', 'CONFIRMED', 'ACTIVE', 'LATE') " +
           "AND b.startDate <= :endDate AND b.endDate >= :startDate")
    boolean existsOverlappingBooking(@Param("vehicleId") Long vehicleId,
                                     @Param("startDate") LocalDate startDate,
                                     @Param("endDate") LocalDate endDate);

    @Query("SELECT b.driver.id FROM Booking b WHERE b.driver IS NOT NULL " +
           "AND b.status IN ('CONFIRMED', 'ACTIVE', 'LATE') " +
           "AND b.startDate <= :endDate AND b.endDate >= :startDate")
    List<Long> findBusyDriverIds(@Param("startDate") LocalDate startDate,
                                 @Param("endDate") LocalDate endDate);
}
