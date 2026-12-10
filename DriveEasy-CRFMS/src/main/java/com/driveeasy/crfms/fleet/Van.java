package com.driveeasy.crfms.fleet;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("VAN")
public class Van extends Vehicle {

    private int totalSeats = 12;
    private double groupSeatingFee = 2000.0;

    @Override
    public double calculateRent(int days) {
        // Assignment 3: days * 11000 PKR + group seating fee
        double rate = getDailyRate() > 0 ? getDailyRate() : 11000.0;
        return (Math.max(1, days) * rate) + groupSeatingFee;
    }

    @Override
    public String getCategoryName() { return "VAN"; }

    public int getTotalSeats() { return totalSeats; }
    public void setTotalSeats(int totalSeats) { this.totalSeats = totalSeats; }
    public double getGroupSeatingFee() { return groupSeatingFee; }
    public void setGroupSeatingFee(double groupSeatingFee) { this.groupSeatingFee = groupSeatingFee; }
}
