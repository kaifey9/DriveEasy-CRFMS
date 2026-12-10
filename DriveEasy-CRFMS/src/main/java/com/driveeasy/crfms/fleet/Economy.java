package com.driveeasy.crfms.fleet;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ECONOMY")
public class Economy extends Vehicle {

    private int smallEngineCc = 1000;

    @Override
    public double calculateRent(int days) {
        // Assignment 3: days * 3000 PKR (or configured dailyRate), no extra charges
        double rate = getDailyRate() > 0 ? getDailyRate() : 3000.0;
        return Math.max(1, days) * rate;
    }

    @Override
    public String getCategoryName() { return "ECONOMY"; }

    public int getSmallEngineCc() { return smallEngineCc; }
    public void setSmallEngineCc(int smallEngineCc) { this.smallEngineCc = smallEngineCc; }
}
