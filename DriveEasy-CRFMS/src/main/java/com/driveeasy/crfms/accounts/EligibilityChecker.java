package com.driveeasy.crfms.accounts;

/**
 * Interface Segregation Principle (ISP): Small focused interface for customer rental eligibility.
 */
public interface EligibilityChecker {
    void validateBookingEligibility(Customer customer, boolean selfDrive);
}
