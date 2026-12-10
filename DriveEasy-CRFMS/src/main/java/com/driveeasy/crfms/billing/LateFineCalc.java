package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.fleet.VehicleCategoryConfig;
import com.driveeasy.crfms.fleet.VehicleCategoryConfigRepository;
import com.driveeasy.crfms.reservation.Booking;
import com.driveeasy.crfms.service.Inspection;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * High-Cohesion Billing Calculator (Assignment 3 Task 8: LateFineCalc / Billing).
 * Computes polymorphic base rent + driver + one-way + late fine/hr + fuel shortfall + extra km + damage,
 * then deducts security deposit to yield refund or balance due.
 */
@Service
public class LateFineCalc {

    private static final int FREE_KM_PER_DAY = 250;
    private static final double EXTRA_KM_RATE = 45.0;      // PKR per extra km
    private static final double FUEL_PERCENT_RATE = 150.0; // PKR per 1% missing fuel

    private final VehicleCategoryConfigRepository categoryConfigRepo;

    public LateFineCalc(VehicleCategoryConfigRepository categoryConfigRepo) {
        this.categoryConfigRepo = categoryConfigRepo;
    }

    public Invoice calculateFinalInvoice(Booking booking, Inspection pickup, Inspection returnInsp,
                                         double damageCost, long manualLateHours) {
        int days = (int) Math.max(1, ChronoUnit.DAYS.between(booking.getStartDate(), booking.getEndDate()));

        // Polymorphic rent calculation on Vehicle subclass (Economy/Sedan/SUV/Luxury/Van)
        double baseRent = booking.getVehicle().calculateRent(days);

        VehicleCategoryConfig cfg = categoryConfigRepo
                .findByCategoryNameIgnoreCase(booking.getVehicle().getCategoryName())
                .orElse(null);

        double lateFinePerHr = cfg != null ? cfg.getLateFinePerHour() : 500.0;
        double driverDaily = cfg != null ? cfg.getDriverDailyCharge() : 2500.0;

        double driverCharges = booking.isNeedDriver() ? days * driverDaily : 0.0;
        double oneWayFee = booking.getOneWayFee();

        // Calculate late hours automatically if past endDate 23:59, or accept staff-recorded late hours
        LocalDateTime dueTime = booking.getEndDate().atTime(23, 59);
        LocalDateTime actualReturn = booking.getActualReturnTime() != null ? booking.getActualReturnTime() : LocalDateTime.now();
        long autoLateHours = actualReturn.isAfter(dueTime) ? Duration.between(dueTime, actualReturn).toHours() : 0;
        long lateHours = Math.max(autoLateHours, Math.max(0, manualLateHours));
        double lateFine = lateHours * lateFinePerHr;

        // Fuel shortfall
        int pickupFuel = pickup != null ? pickup.getFuelLevel() : 100;
        int returnFuel = returnInsp != null ? returnInsp.getFuelLevel() : pickupFuel;
        int fuelShortfallPct = Math.max(0, pickupFuel - returnFuel);
        double fuelCharge = fuelShortfallPct * FUEL_PERCENT_RATE;

        // Extra mileage
        int pickupKm = pickup != null ? pickup.getOdometerKm() : booking.getVehicle().getMileageKm();
        int returnKm = returnInsp != null ? returnInsp.getOdometerKm() : pickupKm;
        int drivenKm = Math.max(0, returnKm - pickupKm);
        int allowedKm = days * FREE_KM_PER_DAY;
        int extraKm = Math.max(0, drivenKm - allowedKm);
        double extraMileageCharge = extraKm * EXTRA_KM_RATE;

        double grossTotal = baseRent + driverCharges + oneWayFee + lateFine + fuelCharge + extraMileageCharge + Math.max(0, damageCost);
        double deposit = booking.getSecurityDepositPaid();
        double refund = Math.max(0, deposit - grossTotal);
        double balanceDue = Math.max(0, grossTotal - deposit);

        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-DE-" + booking.getId() + "-" + (System.currentTimeMillis() % 10000));
        inv.setBooking(booking);
        inv.setRentalDays(days);
        inv.setBaseRent(baseRent);
        inv.setDriverCharges(driverCharges);
        inv.setOneWayFee(oneWayFee);
        inv.setLateHours(lateHours);
        inv.setLateFine(lateFine);
        inv.setFuelShortfallCharge(fuelCharge);
        inv.setExtraKm(extraKm);
        inv.setExtraMileageCharge(extraMileageCharge);
        inv.setDamageCharge(Math.max(0, damageCost));
        inv.setGrossTotal(grossTotal);
        inv.setDepositApplied(deposit);
        inv.setRefundAmount(refund);
        inv.setBalanceDue(balanceDue);
        return inv;
    }
}
