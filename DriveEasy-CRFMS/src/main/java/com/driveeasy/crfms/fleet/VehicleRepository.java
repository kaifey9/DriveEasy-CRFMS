package com.driveeasy.crfms.fleet;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findByBranchId(Long branchId);
    List<Vehicle> findByStatus(VehicleStatus status);
    boolean existsByPlateNo(String plateNo);
}
