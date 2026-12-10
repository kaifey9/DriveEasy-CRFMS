package com.driveeasy.crfms.fleet;

import jakarta.persistence.*;

/**
 * Allows Admin to configure category base rates and extra fees dynamically.
 */
@Entity
@Table(name = "vehicle_category_configs")
public class VehicleCategoryConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String categoryName; // ECONOMY, SEDAN, SUV, LUXURY, VAN

    private double baseDailyRate;
    private double extraCategoryFee;
    private double securityDeposit;
    private double lateFinePerHour;
    private double driverDailyCharge;
    private double oneWayDropoffFee;
    private String description;

    public VehicleCategoryConfig() {}

    public VehicleCategoryConfig(String categoryName, double baseDailyRate, double extraCategoryFee,
                                 double securityDeposit, double lateFinePerHour, double driverDailyCharge,
                                 double oneWayDropoffFee, String description) {
        this.categoryName = categoryName;
        this.baseDailyRate = baseDailyRate;
        this.extraCategoryFee = extraCategoryFee;
        this.securityDeposit = securityDeposit;
        this.lateFinePerHour = lateFinePerHour;
        this.driverDailyCharge = driverDailyCharge;
        this.oneWayDropoffFee = oneWayDropoffFee;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public double getBaseDailyRate() { return baseDailyRate; }
    public void setBaseDailyRate(double baseDailyRate) { this.baseDailyRate = baseDailyRate; }
    public double getExtraCategoryFee() { return extraCategoryFee; }
    public void setExtraCategoryFee(double extraCategoryFee) { this.extraCategoryFee = extraCategoryFee; }
    public double getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(double securityDeposit) { this.securityDeposit = securityDeposit; }
    public double getLateFinePerHour() { return lateFinePerHour; }
    public void setLateFinePerHour(double lateFinePerHour) { this.lateFinePerHour = lateFinePerHour; }
    public double getDriverDailyCharge() { return driverDailyCharge; }
    public void setDriverDailyCharge(double driverDailyCharge) { this.driverDailyCharge = driverDailyCharge; }
    public double getOneWayDropoffFee() { return oneWayDropoffFee; }
    public void setOneWayDropoffFee(double oneWayDropoffFee) { this.oneWayDropoffFee = oneWayDropoffFee; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
