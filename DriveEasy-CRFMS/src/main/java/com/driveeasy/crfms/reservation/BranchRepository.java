package com.driveeasy.crfms.reservation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    List<Branch> findByCityIgnoreCase(String city);
}
