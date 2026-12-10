package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.reservation.Booking;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Composition with Rental/Booking (Assignment 3 Task 5).
 */
@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String invoiceNumber;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    private int rentalDays;
    private double baseRent;
    private double driverCharges;
    private double oneWayFee;
    private long lateHours;
    private double lateFine;
    private double fuelShortfallCharge;
    private int extraKm;
    private double extraMileageCharge;
    private double damageCharge;

    private double grossTotal;
    private double depositApplied;
    private double refundAmount;
    private double balanceDue;

    private LocalDateTime issuedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }
    public int getRentalDays() { return rentalDays; }
    public void setRentalDays(int rentalDays) { this.rentalDays = rentalDays; }
    public double getBaseRent() { return baseRent; }
    public void setBaseRent(double baseRent) { this.baseRent = baseRent; }
    public double getDriverCharges() { return driverCharges; }
    public void setDriverCharges(double driverCharges) { this.driverCharges = driverCharges; }
    public double getOneWayFee() { return oneWayFee; }
    public void setOneWayFee(double oneWayFee) { this.oneWayFee = oneWayFee; }
    public long getLateHours() { return lateHours; }
    public void setLateHours(long lateHours) { this.lateHours = lateHours; }
    public double getLateFine() { return lateFine; }
    public void setLateFine(double lateFine) { this.lateFine = lateFine; }
    public double getFuelShortfallCharge() { return fuelShortfallCharge; }
    public void setFuelShortfallCharge(double fuelShortfallCharge) { this.fuelShortfallCharge = fuelShortfallCharge; }
    public int getExtraKm() { return extraKm; }
    public void setExtraKm(int extraKm) { this.extraKm = extraKm; }
    public double getExtraMileageCharge() { return extraMileageCharge; }
    public void setExtraMileageCharge(double extraMileageCharge) { this.extraMileageCharge = extraMileageCharge; }
    public double getDamageCharge() { return damageCharge; }
    public void setDamageCharge(double damageCharge) { this.damageCharge = damageCharge; }
    public double getGrossTotal() { return grossTotal; }
    public void setGrossTotal(double grossTotal) { this.grossTotal = grossTotal; }
    public double getDepositApplied() { return depositApplied; }
    public void setDepositApplied(double depositApplied) { this.depositApplied = depositApplied; }
    public double getRefundAmount() { return refundAmount; }
    public void setRefundAmount(double refundAmount) { this.refundAmount = refundAmount; }
    public double getBalanceDue() { return balanceDue; }
    public void setBalanceDue(double balanceDue) { this.balanceDue = balanceDue; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }
}
