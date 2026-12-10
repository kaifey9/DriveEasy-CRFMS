package com.driveeasy.crfms.reservation;

import com.driveeasy.crfms.accounts.Customer;
import com.driveeasy.crfms.accounts.Driver;
import com.driveeasy.crfms.fleet.Vehicle;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Low-Coupling Booking Entity (Assignment 3 Task 9):
 * Only linked directly to Customer, Vehicle, Branches, and optional Driver.
 */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pickup_branch_id", nullable = false)
    private Branch pickupBranch;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "return_branch_id", nullable = false)
    private Branch returnBranch;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    private boolean needDriver;
    private double estimatedRent;
    private double securityDepositPaid;
    private double oneWayFee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    private LocalDateTime pickupTime;
    private LocalDateTime actualReturnTime;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public Branch getPickupBranch() { return pickupBranch; }
    public void setPickupBranch(Branch pickupBranch) { this.pickupBranch = pickupBranch; }
    public Branch getReturnBranch() { return returnBranch; }
    public void setReturnBranch(Branch returnBranch) { this.returnBranch = returnBranch; }
    public Driver getDriver() { return driver; }
    public void setDriver(Driver driver) { this.driver = driver; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public boolean isNeedDriver() { return needDriver; }
    public void setNeedDriver(boolean needDriver) { this.needDriver = needDriver; }
    public double getEstimatedRent() { return estimatedRent; }
    public void setEstimatedRent(double estimatedRent) { this.estimatedRent = estimatedRent; }
    public double getSecurityDepositPaid() { return securityDepositPaid; }
    public void setSecurityDepositPaid(double securityDepositPaid) { this.securityDepositPaid = securityDepositPaid; }
    public double getOneWayFee() { return oneWayFee; }
    public void setOneWayFee(double oneWayFee) { this.oneWayFee = oneWayFee; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public LocalDateTime getPickupTime() { return pickupTime; }
    public void setPickupTime(LocalDateTime pickupTime) { this.pickupTime = pickupTime; }
    public LocalDateTime getActualReturnTime() { return actualReturnTime; }
    public void setActualReturnTime(LocalDateTime actualReturnTime) { this.actualReturnTime = actualReturnTime; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
