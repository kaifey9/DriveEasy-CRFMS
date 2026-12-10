package com.driveeasy.crfms.accounts;

import jakarta.persistence.*;

@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "user_id")
public class Admin extends User {

    private String accessLevel = "SUPER_ADMIN";

    public Admin() {
        setRole(Role.ADMIN);
    }

    public Admin(String name, String email, String phone, String passwordHash, String accessLevel) {
        super(name, email, phone, passwordHash, Role.ADMIN);
        this.accessLevel = accessLevel;
    }

    @Override
    public String getDashboardTitle() {
        return "Admin Executive Dashboard";
    }

    public String getAccessLevel() { return accessLevel; }
    public void setAccessLevel(String accessLevel) { this.accessLevel = accessLevel; }
}
