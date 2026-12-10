package com.driveeasy.crfms.fleet;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("LUXURY")
public class Luxury extends Vehicle {

    private double luxurySecurityFee = 3500.0;

    @Override
    public double calculateRent(int days) {
        // Assignment 3: days * 16000 PKR + luxury security fee
        double rate = getDailyRate() > 0 ? getDailyRate() : 16000.0;
        return (Math.max(1, days) * rate) + luxurySecurityFee;
    }

    @Override
    public String getCategoryName() { return "LUXURY"; }

    public double getLuxurySecurityFee() { return luxurySecurityFee; }
    public void setLuxurySecurityFee(double luxurySecurityFee) { this.luxurySecurityFee = luxurySecurityFee; }
}
