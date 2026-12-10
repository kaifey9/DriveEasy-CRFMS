package com.driveeasy.crfms.service;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaintenanceScheduleRepository extends JpaRepository<MaintenanceSchedule, Long> {
    List<MaintenanceSchedule> findByVehicleIdOrderByDueDateDesc(Long vehicleId);
    List<MaintenanceSchedule> findByStatusNot(MaintenanceStatus status);
}
