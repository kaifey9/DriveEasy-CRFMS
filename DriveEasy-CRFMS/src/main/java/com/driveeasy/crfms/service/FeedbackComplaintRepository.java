package com.driveeasy.crfms.service;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackComplaintRepository extends JpaRepository<FeedbackComplaint, Long> {
    List<FeedbackComplaint> findAllByOrderByCreatedAtDesc();
    List<FeedbackComplaint> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
