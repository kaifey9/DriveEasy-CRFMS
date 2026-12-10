package com.driveeasy.crfms.fleet;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("SEDAN")
public class Sedan extends Vehicle {

    private int trunkSizeLiters = 470;
    private double standardTax = 500.0;

    @Override
    public double calculateRent(int days) {
        // Assignment 3: days * 5000 PKR + standard tax
        double rate = getDailyRate() > 0 ? getDailyRate() : 5000.0;
        return (Math.max(1, days) * rate) + standardTax;
    }

    @Override
    public String getCategoryName() { return "SEDAN"; }

    public int getTrunkSizeLiters() { return trunkSizeLiters; }
    public void setTrunkSizeLiters(int trunkSizeLiters) { this.trunkSizeLiters = trunkSizeLiters; }
    public double getStandardTax() { return standardTax; }
    public void setStandardTax(double standardTax) { this.standardTax = standardTax; }
}
