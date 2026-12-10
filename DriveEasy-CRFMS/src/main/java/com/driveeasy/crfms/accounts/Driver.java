package com.driveeasy.crfms.accounts;

import com.driveeasy.crfms.reservation.Branch;
import jakarta.persistence.*;

@Entity
@Table(name = "drivers")
@PrimaryKeyJoinColumn(name = "user_id")
public class Driver extends User {

    private String licenseNo;

    @Column(nullable = false)
    private boolean available = true;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    public Driver() {
        setRole(Role.DRIVER);
    }

    public Driver(String name, String email, String phone, String passwordHash, String licenseNo, Branch branch) {
        super(name, email, phone, passwordHash, Role.DRIVER);
        this.licenseNo = licenseNo;
        this.branch = branch;
    }

    @Override
    public String getDashboardTitle() {
        return "Driver Trip Dashboard";
    }

    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public Branch getBranch() { return branch; }
    public void setBranch(Branch branch) { this.branch = branch; }
}
