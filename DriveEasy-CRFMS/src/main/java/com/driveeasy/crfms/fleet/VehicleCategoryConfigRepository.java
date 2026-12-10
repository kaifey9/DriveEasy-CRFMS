package com.driveeasy.crfms.fleet;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VehicleCategoryConfigRepository extends JpaRepository<VehicleCategoryConfig, Long> {
    Optional<VehicleCategoryConfig> findByCategoryNameIgnoreCase(String categoryName);
}
