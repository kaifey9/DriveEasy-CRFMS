package com.driveeasy.crfms.accounts;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "customers")
@PrimaryKeyJoinColumn(name = "user_id")
public class Customer extends User {

    private String cnicNo;
    private String licenseNo;
    private LocalDate dateOfBirth;
    private LocalDate licenseExpiryDate;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(nullable = false)
    private boolean blacklisted = false;

    private String blacklistReason;

    public Customer() {
        setRole(Role.CUSTOMER);
    }

    public Customer(String name, String email, String phone, String passwordHash,
                    String cnicNo, String licenseNo, LocalDate dateOfBirth, LocalDate licenseExpiryDate) {
        super(name, email, phone, passwordHash, Role.CUSTOMER);
        this.cnicNo = cnicNo;
        this.licenseNo = licenseNo;
        this.dateOfBirth = dateOfBirth;
        this.licenseExpiryDate = licenseExpiryDate;
    }

    @Override
    public String getDashboardTitle() {
        return "Customer Portal - DriveEasy Rentals";
    }

    public String getCnicNo() { return cnicNo; }
    public void setCnicNo(String cnicNo) { this.cnicNo = cnicNo; }
    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public LocalDate getLicenseExpiryDate() { return licenseExpiryDate; }
    public void setLicenseExpiryDate(LocalDate licenseExpiryDate) { this.licenseExpiryDate = licenseExpiryDate; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public boolean isBlacklisted() { return blacklisted; }
    public void setBlacklisted(boolean blacklisted) { this.blacklisted = blacklisted; }
    public String getBlacklistReason() { return blacklistReason; }
    public void setBlacklistReason(String blacklistReason) { this.blacklistReason = blacklistReason; }
}
