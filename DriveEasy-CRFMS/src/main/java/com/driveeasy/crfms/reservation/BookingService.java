package com.driveeasy.crfms.reservation;

import com.driveeasy.crfms.accounts.*;
import com.driveeasy.crfms.billing.*;
import com.driveeasy.crfms.fleet.*;
import com.driveeasy.crfms.service.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Coordinates end-to-end rental workflows while delegating specialized responsibilities
 * to high-cohesion services (CNICVerifier, LateFineCalc, SMSAlert) per SOLID principles.
 */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final DriverRepository driverRepository;
    private final PaymentRepository paymentRepository;
    private final RentalAgreementRepository agreementRepository;
    private final TripRepository tripRepository;
    private final InspectionRepository inspectionRepository;
    private final InvoiceRepository invoiceRepository;
    private final MaintenanceScheduleRepository maintenanceRepository;
    private final VehicleCategoryConfigRepository categoryConfigRepo;
    private final UserRepository userRepository;
    private final EligibilityChecker eligibilityChecker;
    private final LateFineCalc lateFineCalc;
    private final NotificationChannel notificationChannel;

    public BookingService(BookingRepository bookingRepository,
                          VehicleRepository vehicleRepository,
                          BranchRepository branchRepository,
                          DriverRepository driverRepository,
                          PaymentRepository paymentRepository,
                          RentalAgreementRepository agreementRepository,
                          TripRepository tripRepository,
                          InspectionRepository inspectionRepository,
                          InvoiceRepository invoiceRepository,
                          MaintenanceScheduleRepository maintenanceRepository,
                          VehicleCategoryConfigRepository categoryConfigRepo,
                          UserRepository userRepository,
                          EligibilityChecker eligibilityChecker,
                          LateFineCalc lateFineCalc,
                          NotificationChannel notificationChannel) {
        this.bookingRepository = bookingRepository;
        this.vehicleRepository = vehicleRepository;
        this.branchRepository = branchRepository;
        this.driverRepository = driverRepository;
        this.paymentRepository = paymentRepository;
        this.agreementRepository = agreementRepository;
        this.tripRepository = tripRepository;
        this.inspectionRepository = inspectionRepository;
        this.invoiceRepository = invoiceRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.categoryConfigRepo = categoryConfigRepo;
        this.userRepository = userRepository;
        this.eligibilityChecker = eligibilityChecker;
        this.lateFineCalc = lateFineCalc;
        this.notificationChannel = notificationChannel;
    }

    public List<Vehicle> searchAvailableVehicles(String city, Long branchId, LocalDate startDate, LocalDate endDate,
                                                 String category, Double maxPrice, String transmission) {
        List<Vehicle> all = vehicleRepository.findAll();
        return all.stream().filter(v -> {
            if (v.getStatus() == VehicleStatus.UNDER_MAINTENANCE || v.getStatus() == VehicleStatus.RETIRED) {
                return false;
            }
            if (city != null && !city.isBlank()) {
                if (v.getBranch() == null || !v.getBranch().getCity().equalsIgnoreCase(city.trim())) return false;
            }
            if (branchId != null) {
                if (v.getBranch() == null || !v.getBranch().getId().equals(branchId)) return false;
            }
            if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
                if (!v.getCategoryName().equalsIgnoreCase(category.trim())) return false;
            }
            if (maxPrice != null && maxPrice > 0) {
                if (v.getDailyRate() > maxPrice) return false;
            }
            if (transmission != null && !transmission.isBlank() && !"ALL".equalsIgnoreCase(transmission)) {
                if (!v.getTransmission().equalsIgnoreCase(transmission.trim())) return false;
            }
            if (startDate != null && endDate != null) {
                if (bookingRepository.existsOverlappingBooking(v.getId(), startDate, endDate)) {
                    return false;
                }
            } else {
                if (v.getStatus() != VehicleStatus.AVAILABLE) return false;
            }
            return true;
        }).toList();
    }

    @Transactional
    public Map<String, Object> createBooking(Customer customer, Long vehicleId, Long returnBranchId,
                                             LocalDate startDate, LocalDate endDate,
                                             boolean needDriver, String paymentMethod) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Invalid booking date range.");
        }
        // Validate CNIC, license expiry, age >= 21 (if self-drive), and blacklist status
        eligibilityChecker.validateBookingEligibility(customer, !needDriver);

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));

        if (vehicle.getStatus() == VehicleStatus.UNDER_MAINTENANCE || vehicle.getStatus() == VehicleStatus.RETIRED) {
            throw new IllegalStateException("This vehicle is currently under maintenance and cannot be booked.");
        }

        // Strict double-booking prevention
        if (bookingRepository.existsOverlappingBooking(vehicle.getId(), startDate, endDate)) {
            throw new IllegalStateException("Vehicle " + vehicle.getPlateNo() + " is already booked for the selected dates.");
        }

        Branch pickupBranch = vehicle.getBranch();
        Branch returnBranch = returnBranchId != null
                ? branchRepository.findById(returnBranchId).orElse(pickupBranch)
                : pickupBranch;

        int days = (int) Math.max(1, ChronoUnit.DAYS.between(startDate, endDate));
        double baseRent = vehicle.calculateRent(days); // Polymorphic call!

        VehicleCategoryConfig cfg = categoryConfigRepo
                .findByCategoryNameIgnoreCase(vehicle.getCategoryName())
                .orElse(null);

        double deposit = cfg != null ? cfg.getSecurityDeposit() : 10000.0;
        double driverCharge = needDriver ? days * (cfg != null ? cfg.getDriverDailyCharge() : 2500.0) : 0.0;
        double oneWayFee = (!pickupBranch.getId().equals(returnBranch.getId()))
                ? (cfg != null ? cfg.getOneWayDropoffFee() : 3000.0)
                : 0.0;

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setPickupBranch(pickupBranch);
        booking.setReturnBranch(returnBranch);
        booking.setStartDate(startDate);
        booking.setEndDate(endDate);
        booking.setNeedDriver(needDriver);
        booking.setOneWayFee(oneWayFee);
        booking.setEstimatedRent(baseRent + driverCharge + oneWayFee);
        booking.setSecurityDepositPaid(deposit);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking = bookingRepository.save(booking);

        // Automatic vehicle status transition
        vehicle.setStatus(VehicleStatus.BOOKED);
        vehicleRepository.save(vehicle);

        // Simulated security deposit payment
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(deposit);
        payment.setPaymentType("SECURITY_DEPOSIT");
        payment.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod : "CARD_SIMULATED");
        payment.setTransactionRef("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setStatus("PAID");
        paymentRepository.save(payment);

        // Generate Digital Rental Agreement
        RentalAgreement agreement = new RentalAgreement();
        agreement.setBooking(booking);
        agreement.setTermsText(String.format(
                "DriveEasy Rentals Digital Agreement | Booking #%d | Customer: %s (CNIC: %s) | Vehicle: %s %s (%s) | " +
                "Dates: %s to %s | Security Deposit Paid: PKR %.0f | Free Mileage: 250 km/day (PKR 45/extra km) | " +
                "Fuel must be returned at pickup level. Late returns incur hourly fines.",
                booking.getId(), customer.getName(), customer.getCnicNo(),
                vehicle.getMake(), vehicle.getModel(), vehicle.getPlateNo(),
                startDate, endDate, deposit));
        agreementRepository.save(agreement);

        // Create Trip record if driver requested
        if (needDriver) {
            Trip trip = new Trip();
            trip.setBooking(booking);
            trip.setStatus(TripStatus.NOT_ASSIGNED);
            tripRepository.save(trip);
        }

        // Send in-app confirmation & pickup reminder
        notificationChannel.sendAlert(customer, "BOOKING_CONFIRMED",
                String.format("Booking #%d confirmed for %s %s (%s) from %s to %s. Deposit PKR %.0f paid (%s).",
                        booking.getId(), vehicle.getMake(), vehicle.getModel(), vehicle.getPlateNo(),
                        startDate, endDate, deposit, payment.getTransactionRef()));

        if (startDate.equals(LocalDate.now()) || startDate.equals(LocalDate.now().plusDays(1))) {
            notificationChannel.sendAlert(customer, "PICKUP_REMINDER",
                    "Reminder: Your vehicle pickup for Booking #" + booking.getId() + " at " + pickupBranch.getName() + " is on " + startDate + ".");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("booking", booking);
        result.put("payment", payment);
        result.put("agreement", agreement);
        return result;
    }

    @Transactional
    public Booking cancelBooking(Long bookingId, User actor) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (actor.getRole() == Role.CUSTOMER && !booking.getCustomer().getId().equals(actor.getId())) {
            throw new SecurityException("You can only cancel your own bookings.");
        }
        if (booking.getStatus() == BookingStatus.ACTIVE || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a booking that is already active or completed.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        // Refund deposit simulation
        Payment refund = new Payment();
        refund.setBooking(booking);
        refund.setAmount(booking.getSecurityDepositPaid());
        refund.setPaymentType("REFUND");
        refund.setPaymentMethod("CARD_SIMULATED");
        refund.setTransactionRef("RFD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        refund.setStatus("REFUNDED");
        paymentRepository.save(refund);

        // Free vehicle if currently BOOKED
        Vehicle v = booking.getVehicle();
        if (v.getStatus() == VehicleStatus.BOOKED) {
            v.setStatus(VehicleStatus.AVAILABLE);
            vehicleRepository.save(v);
        }

        notificationChannel.sendAlert(booking.getCustomer(), "BOOKING_CANCELLED",
                "Booking #" + booking.getId() + " has been cancelled. Security deposit PKR " +
                        String.format("%.0f", booking.getSecurityDepositPaid()) + " refunded.");
        return booking;
    }

    @Transactional
    public Trip assignDriver(Long bookingId, Long driverId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new IllegalArgumentException("Driver not found."));

        List<Long> busyDrivers = bookingRepository.findBusyDriverIds(booking.getStartDate(), booking.getEndDate());
        if (busyDrivers.contains(driverId) && (booking.getDriver() == null || !booking.getDriver().getId().equals(driverId))) {
            throw new IllegalStateException("Driver " + driver.getName() + " is already assigned on overlapping dates.");
        }

        booking.setDriver(driver);
        booking.setNeedDriver(true);
        bookingRepository.save(booking);

        Trip trip = tripRepository.findByBookingId(bookingId).orElseGet(() -> {
            Trip t = new Trip();
            t.setBooking(booking);
            return t;
        });
        trip.setDriver(driver);
        trip.setStatus(TripStatus.ASSIGNED);
        trip.setUpdatedAt(LocalDateTime.now());
        trip = tripRepository.save(trip);

        notificationChannel.sendAlert(driver, "DRIVER_ASSIGNED",
                "You have been assigned to Booking #" + booking.getId() + " (" + booking.getVehicle().getPlateNo() +
                        ") from " + booking.getStartDate() + " to " + booking.getEndDate() + ".");
        notificationChannel.sendAlert(booking.getCustomer(), "DRIVER_ASSIGNED",
                "Driver " + driver.getName() + " (" + driver.getPhone() + ") has been assigned to your Booking #" + booking.getId() + ".");
        return trip;
    }

    @Transactional
    public Map<String, Object> processPickup(Long bookingId, BranchStaff staff, int fuelLevel,
                                             int odometerKm, String photoUrl, String notes) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        RentalAgreement agreement = agreementRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalStateException("Rental agreement not found."));

        if (!agreement.isSigned()) {
            throw new IllegalStateException("Customer must digitally sign the Rental Agreement before pickup.");
        }

        Inspection insp = new Inspection();
        insp.setBooking(booking);
        insp.setInspectionType("PICKUP");
        insp.setFuelLevel(fuelLevel);
        insp.setOdometerKm(odometerKm);
        insp.setPhotoUrl(photoUrl);
        insp.setConditionNotes(notes);
        insp.setInspectedBy(staff);
        inspectionRepository.save(insp);

        booking.setStatus(BookingStatus.ACTIVE);
        booking.setPickupTime(LocalDateTime.now());
        bookingRepository.save(booking);

        Vehicle v = booking.getVehicle();
        v.setStatus(VehicleStatus.RENTED);
        v.setFuelLevel(fuelLevel);
        v.setMileageKm(odometerKm);
        vehicleRepository.save(v);

        notificationChannel.sendAlert(booking.getCustomer(), "RETURN_REMINDER",
                "Pickup completed for Booking #" + booking.getId() + ". Please return " + v.getPlateNo() +
                        " to " + booking.getReturnBranch().getName() + " by " + booking.getEndDate() + ".");

        return Map.of("booking", booking, "inspection", insp);
    }

    @Transactional
    public Map<String, Object> processReturnAndBilling(Long bookingId, BranchStaff staff, int fuelLevel,
                                                       int odometerKm, String photoUrl, String notes,
                                                       double damageCost, long manualLateHours) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        Inspection pickup = inspectionRepository.findByBookingIdAndInspectionType(bookingId, "PICKUP").orElse(null);

        Inspection returnInsp = new Inspection();
        returnInsp.setBooking(booking);
        returnInsp.setInspectionType("RETURN");
        returnInsp.setFuelLevel(fuelLevel);
        returnInsp.setOdometerKm(odometerKm);
        returnInsp.setPhotoUrl(photoUrl);
        returnInsp.setConditionNotes(notes);
        returnInsp.setEstimatedDamageCost(damageCost);
        returnInsp.setInspectedBy(staff);
        inspectionRepository.save(returnInsp);

        booking.setActualReturnTime(LocalDateTime.now());
        booking.setStatus(BookingStatus.COMPLETED);
        bookingRepository.save(booking);

        // Calculate final invoice using high-cohesion LateFineCalc
        Invoice invoice = lateFineCalc.calculateFinalInvoice(booking, pickup, returnInsp, damageCost, manualLateHours);
        invoice = invoiceRepository.save(invoice);

        // Update Vehicle status, location (return branch), mileage, and fuel
        Vehicle v = booking.getVehicle();
        v.setMileageKm(odometerKm);
        v.setFuelLevel(fuelLevel);
        v.setBranch(booking.getReturnBranch());
        if (damageCost > 0) {
            v.setStatus(VehicleStatus.UNDER_MAINTENANCE);
            MaintenanceSchedule ms = new MaintenanceSchedule();
            ms.setVehicle(v);
            ms.setServiceType("Damage Repair (Return Booking #" + booking.getId() + ")");
            ms.setDueDate(LocalDate.now());
            ms.setCost(damageCost);
            ms.setStatus(MaintenanceStatus.IN_PROGRESS);
            ms.setNotes(notes);
            maintenanceRepository.save(ms);
        } else {
            v.setStatus(VehicleStatus.AVAILABLE);
        }
        vehicleRepository.save(v);

        // Complete trip if driver was assigned
        tripRepository.findByBookingId(bookingId).ifPresent(t -> {
            t.setStatus(TripStatus.COMPLETED);
            t.setUpdatedAt(LocalDateTime.now());
            tripRepository.save(t);
        });

        // Record settlement/refund payment
        Payment p = new Payment();
        p.setBooking(booking);
        if (invoice.getRefundAmount() > 0) {
            p.setAmount(invoice.getRefundAmount());
            p.setPaymentType("REFUND");
            p.setStatus("REFUNDED");
        } else {
            p.setAmount(invoice.getBalanceDue());
            p.setPaymentType("FINAL_SETTLEMENT");
            p.setStatus("PAID");
        }
        p.setPaymentMethod("CARD_SIMULATED");
        p.setTransactionRef("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        paymentRepository.save(p);

        notificationChannel.sendAlert(booking.getCustomer(), "INVOICE_GENERATED",
                String.format("Return completed for Booking #%d. Invoice %s: Gross PKR %.0f, Deposit PKR %.0f, Refund PKR %.0f, Balance Due PKR %.0f.",
                        booking.getId(), invoice.getInvoiceNumber(), invoice.getGrossTotal(),
                        invoice.getDepositApplied(), invoice.getRefundAmount(), invoice.getBalanceDue()));

        // Check if mileage triggered any scheduled maintenance alerts
        checkMaintenanceAndLateAlerts();

        return Map.of("booking", booking, "inspection", returnInsp, "invoice", invoice);
    }

    /**
     * Runs daily (and on demand) to alert Fleet Managers for due maintenance and customers/staff for late returns.
     */
    @Scheduled(fixedRate = 3600000)
    public void checkMaintenanceAndLateAlerts() {
        List<User> fleetManagers = userRepository.findByRole(Role.FLEET_MANAGER);
        LocalDate thresholdDate = LocalDate.now().plusDays(7);

        for (MaintenanceSchedule ms : maintenanceRepository.findByStatusNot(MaintenanceStatus.COMPLETED)) {
            boolean dueByDate = ms.getDueDate() != null && !ms.getDueDate().isAfter(thresholdDate);
            boolean dueByKm = ms.getDueMileageKm() != null && ms.getVehicle().getMileageKm() >= ms.getDueMileageKm();
            if ((dueByDate || dueByKm) && !ms.isAlertSent()) {
                for (User fm : fleetManagers) {
                    notificationChannel.sendAlert(fm, "MAINTENANCE_DUE",
                            "Maintenance Due: " + ms.getVehicle().getPlateNo() + " (" + ms.getServiceType() +
                                    ") - Due Date: " + ms.getDueDate() + ", Odometer: " + ms.getVehicle().getMileageKm() + " km.");
                }
                ms.setAlertSent(true);
                maintenanceRepository.save(ms);
            }
        }

        // Check overdue active bookings
        for (Booking b : bookingRepository.findByStatus(BookingStatus.ACTIVE)) {
            if (b.getEndDate().isBefore(LocalDate.now())) {
                b.setStatus(BookingStatus.LATE);
                bookingRepository.save(b);
                notificationChannel.sendAlert(b.getCustomer(), "LATE_RETURN",
                        "URGENT: Booking #" + b.getId() + " (" + b.getVehicle().getPlateNo() + ") is overdue! Hourly late fines apply.");
            }
        }
    }
}
