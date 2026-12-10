package com.driveeasy.crfms.service;

import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.fleet.Vehicle;
import com.driveeasy.crfms.fleet.VehicleRepository;
import com.driveeasy.crfms.fleet.VehicleStatus;
import com.driveeasy.crfms.reservation.Booking;
import com.driveeasy.crfms.reservation.BookingRepository;
import com.driveeasy.crfms.reservation.BookingStatus;
import com.driveeasy.crfms.reservation.Branch;
import com.driveeasy.crfms.reservation.BranchRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * High-Cohesion ReportMaker class from Assignment 3 (Task 8).
 */
@Service
public class ReportMaker implements ReportExporter {

    private final BranchRepository branchRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final InvoiceRepository invoiceRepository;
    private final MaintenanceScheduleRepository maintenanceRepository;

    public ReportMaker(BranchRepository branchRepository,
                       VehicleRepository vehicleRepository,
                       BookingRepository bookingRepository,
                       InvoiceRepository invoiceRepository,
                       MaintenanceScheduleRepository maintenanceRepository) {
        this.branchRepository = branchRepository;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.invoiceRepository = invoiceRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    @Override
    public Map<String, Object> buildExecutiveDashboard() {
        List<Branch> branches = branchRepository.findAll();
        List<Vehicle> vehicles = vehicleRepository.findAll();
        List<Booking> bookings = bookingRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();
        List<MaintenanceSchedule> pendingMaint = maintenanceRepository.findByStatusNot(MaintenanceStatus.COMPLETED);

        Map<String, Double> revenuePerBranch = new LinkedHashMap<>();
        for (Branch b : branches) {
            revenuePerBranch.put(b.getCity() + " - " + b.getName(), 0.0);
        }
        double totalRevenue = 0.0;
        for (Invoice inv : invoices) {
            String key = inv.getBooking().getPickupBranch().getCity() + " - " + inv.getBooking().getPickupBranch().getName();
            revenuePerBranch.put(key, revenuePerBranch.getOrDefault(key, 0.0) + inv.getGrossTotal());
            totalRevenue += inv.getGrossTotal();
        }
        // Also count estimated revenue for active/confirmed bookings so live demo shows rich data
        for (Booking b : bookings) {
            if (b.getStatus() == BookingStatus.ACTIVE || b.getStatus() == BookingStatus.CONFIRMED) {
                String key = b.getPickupBranch().getCity() + " - " + b.getPickupBranch().getName();
                revenuePerBranch.put(key, revenuePerBranch.getOrDefault(key, 0.0) + b.getEstimatedRent());
            }
        }

        long activeRentals = bookings.stream().filter(b -> b.getStatus() == BookingStatus.ACTIVE).count();
        long lateRentals = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.LATE ||
                        (b.getStatus() == BookingStatus.ACTIVE && b.getEndDate().isBefore(LocalDate.now())))
                .count();

        Map<String, Long> vehicleRentCounts = bookings.stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .collect(Collectors.groupingBy(
                        b -> b.getVehicle().getMake() + " " + b.getVehicle().getModel() + " (" + b.getVehicle().getPlateNo() + ")",
                        Collectors.counting()));

        List<Map<String, Object>> mostRented = vehicleRentCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("vehicle", e.getKey());
                    m.put("rentals", e.getValue());
                    return m;
                }).toList();

        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        for (VehicleStatus s : VehicleStatus.values()) {
            statusBreakdown.put(s.name(), vehicles.stream().filter(v -> v.getStatus() == s).count());
        }

        long busyVehicles = vehicles.stream()
                .filter(v -> v.getStatus() == VehicleStatus.BOOKED || v.getStatus() == VehicleStatus.RENTED)
                .count();
        double utilizationPct = vehicles.isEmpty() ? 0.0 : Math.round((busyVehicles * 1000.0) / vehicles.size()) / 10.0;

        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("totalRevenue", totalRevenue);
        dashboard.put("revenuePerBranch", revenuePerBranch);
        dashboard.put("activeRentals", activeRentals);
        dashboard.put("lateRentals", lateRentals);
        dashboard.put("totalBookings", bookings.size());
        dashboard.put("totalVehicles", vehicles.size());
        dashboard.put("fleetUtilizationPct", utilizationPct);
        dashboard.put("vehicleStatusBreakdown", statusBreakdown);
        dashboard.put("mostRentedVehicles", mostRented);
        dashboard.put("pendingMaintenanceCount", pendingMaint.size());
        dashboard.put("pendingMaintenance", pendingMaint);
        return dashboard;
    }

    @Override
    public String exportRevenueCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("InvoiceNo,BookingID,Customer,Vehicle,PickupBranch,Days,BaseRent,DriverCharges,OneWayFee,LateFine,FuelCharge,ExtraKmCharge,DamageCharge,GrossTotal,Deposit,Refund,BalanceDue
");
        for (Invoice i : invoiceRepository.findAll()) {
            sb.append(String.format("%s,%d,"%s","%s %s (%s)","%s",%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f
",
                    i.getInvoiceNumber(),
                    i.getBooking().getId(),
                    i.getBooking().getCustomer().getName(),
                    i.getBooking().getVehicle().getMake(),
                    i.getBooking().getVehicle().getModel(),
                    i.getBooking().getVehicle().getPlateNo(),
                    i.getBooking().getPickupBranch().getCity(),
                    i.getRentalDays(),
                    i.getBaseRent(),
                    i.getDriverCharges(),
                    i.getOneWayFee(),
                    i.getLateFine(),
                    i.getFuelShortfallCharge(),
                    i.getExtraMileageCharge(),
                    i.getDamageCharge(),
                    i.getGrossTotal(),
                    i.getDepositApplied(),
                    i.getRefundAmount(),
                    i.getBalanceDue()));
        }
        return sb.toString();
    }

    @Override
    public String exportFleetUsageCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("VehicleID,PlateNo,Category,Make,Model,Transmission,BranchCity,DailyRatePKR,MileageKm,FuelPct,Status
");
        for (Vehicle v : vehicleRepository.findAll()) {
            sb.append(String.format("%d,%s,%s,%s,%s,%s,%s,%.2f,%d,%d,%s
",
                    v.getId(),
                    v.getPlateNo(),
                    v.getCategoryName(),
                    v.getMake(),
                    v.getModel(),
                    v.getTransmission(),
                    v.getBranch() != null ? v.getBranch().getCity() : "N/A",
                    v.getDailyRate(),
                    v.getMileageKm(),
                    v.getFuelLevel(),
                    v.getStatus()));
        }
        return sb.toString();
    }
}
