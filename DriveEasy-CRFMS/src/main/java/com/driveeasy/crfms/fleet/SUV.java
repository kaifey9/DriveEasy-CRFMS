package com.driveeasy.crfms.fleet;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("SUV")
public class SUV extends Vehicle {

    private boolean offRoadMode = true;
    private double mountainAllowance = 1500.0;

    @Override
    public double calculateRent(int days) {
        // Assignment 3: days * 8500 PKR + mountain allowance
        double rate = getDailyRate() > 0 ? getDailyRate() : 8500.0;
        return (Math.max(1, days) * rate) + mountainAllowance;
    }

    @Override
    public String getCategoryName() { return "SUV"; }

    public boolean isOffRoadMode() { return offRoadMode; }
    public void setOffRoadMode(boolean offRoadMode) { this.offRoadMode = offRoadMode; }
    public double getMountainAllowance() { return mountainAllowance; }
    public void setMountainAllowance(double mountainAllowance) { this.mountainAllowance = mountainAllowance; }
}
