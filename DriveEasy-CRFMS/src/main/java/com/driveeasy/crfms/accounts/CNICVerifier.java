package com.driveeasy.crfms.accounts;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

/**
 * High-Cohesion class from Assignment 3 (Task 8).
 * Single Responsibility: Validates CNIC, driving license expiry, age >= 21, and blacklist status.
 */
@Service
public class CNICVerifier implements EligibilityChecker {

    private final DocumentRepository documentRepository;

    public CNICVerifier(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Override
    public void validateBookingEligibility(Customer customer, boolean selfDrive) {
        if (customer.isBlacklisted()) {
            throw new IllegalStateException("Customer is blacklisted and cannot book vehicles. Reason: " +
                    (customer.getBlacklistReason() != null ? customer.getBlacklistReason() : "Policy violation"));
        }

        List<Document> docs = documentRepository.findByCustomerId(customer.getId());
        boolean cnicApproved = docs.stream()
                .anyMatch(d -> "CNIC".equalsIgnoreCase(d.getDocumentType()) && d.getStatus() == DocumentStatus.APPROVED);

        if (!cnicApproved && !customer.isVerified()) {
            throw new IllegalStateException("Your CNIC must be uploaded and approved by Branch Staff before booking.");
        }

        if (selfDrive) {
            if (customer.getDateOfBirth() == null) {
                throw new IllegalStateException("Date of birth is required for self-drive rentals (minimum age 21).");
            }
            int age = Period.between(customer.getDateOfBirth(), LocalDate.now()).getYears();
            if (age < 21) {
                throw new IllegalStateException("Self-drive rentals require the customer to be at least 21 years old. Current age: " + age);
            }

            Document licenseDoc = docs.stream()
                    .filter(d -> "DRIVING_LICENSE".equalsIgnoreCase(d.getDocumentType()) && d.getStatus() == DocumentStatus.APPROVED)
                    .findFirst()
                    .orElse(null);

            LocalDate expiry = licenseDoc != null && licenseDoc.getExpiryDate() != null
                    ? licenseDoc.getExpiryDate()
                    : customer.getLicenseExpiryDate();

            if (licenseDoc == null && !customer.isVerified()) {
                throw new IllegalStateException("An approved Driving License is required for self-drive rentals.");
            }
            if (expiry == null || expiry.isBefore(LocalDate.now())) {
                if (licenseDoc != null) {
                    licenseDoc.setStatus(DocumentStatus.EXPIRED);
                    documentRepository.save(licenseDoc);
                }
                throw new IllegalStateException("Cannot rent self-drive with an expired driving license.");
            }
        }
    }
}
