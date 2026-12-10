package com.driveeasy.crfms.accounts;

import com.driveeasy.crfms.reservation.Branch;
import jakarta.persistence.*;

@Entity
@Table(name = "branch_staff")
@PrimaryKeyJoinColumn(name = "user_id")
public class BranchStaff extends User {

    private String staffCode;

    // Aggregation: BranchStaff can exist independently if a branch closes
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    public BranchStaff() {
        setRole(Role.BRANCH_STAFF);
    }

    public BranchStaff(String name, String email, String phone, String passwordHash, String staffCode, Branch branch) {
        super(name, email, phone, passwordHash, Role.BRANCH_STAFF);
        this.staffCode = staffCode;
        this.branch = branch;
    }

    @Override
    public String getDashboardTitle() {
        return "Branch Staff Operations Dashboard";
    }

    public String getStaffCode() { return staffCode; }
    public void setStaffCode(String staffCode) { this.staffCode = staffCode; }
    public Branch getBranch() { return branch; }
    public void setBranch(Branch branch) { this.branch = branch; }
}
