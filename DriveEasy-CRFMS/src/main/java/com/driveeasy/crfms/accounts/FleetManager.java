package com.driveeasy.crfms.accounts;

import jakarta.persistence.*;

@Entity
@Table(name = "fleet_managers")
@PrimaryKeyJoinColumn(name = "user_id")
public class FleetManager extends User {

    private String zoneName;

    public FleetManager() {
        setRole(Role.FLEET_MANAGER);
    }

    public FleetManager(String name, String email, String phone, String passwordHash, String zoneName) {
        super(name, email, phone, passwordHash, Role.FLEET_MANAGER);
        this.zoneName = zoneName;
    }

    @Override
    public String getDashboardTitle() {
        return "Fleet Manager Control Center";
    }

    public String getZoneName() { return zoneName; }
    public void setZoneName(String zoneName) { this.zoneName = zoneName; }
}
