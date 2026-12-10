package com.driveeasy.crfms.config;

import com.driveeasy.crfms.accounts.*;
import com.driveeasy.crfms.billing.*;
import com.driveeasy.crfms.fleet.*;
import com.driveeasy.crfms.reservation.*;
import com.driveeasy.crfms.service.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final BranchRepository branchRepo;
    private final UserRepository userRepo;
    private final VehicleCategoryConfigRepository catRepo;
    private final VehicleRepository vehicleRepo;
    private final DocumentRepository docRepo;
    private final BookingRepository bookingRepo;
    private final RentalAgreementRepository agreementRepo;
    private final PaymentRepository paymentRepo;
    private final InspectionRepository inspectionRepo;
    private final InvoiceRepository invoiceRepo;
    private final TripRepository tripRepo;
    private final MaintenanceScheduleRepository maintRepo;
    private final NotificationRepository notifRepo;
    private final FeedbackComplaintRepository feedbackRepo;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(BranchRepository branchRepo, UserRepository userRepo,
                           VehicleCategoryConfigRepository catRepo, VehicleRepository vehicleRepo,
                           DocumentRepository docRepo, BookingRepository bookingRepo,
                           RentalAgreementRepository agreementRepo, PaymentRepository paymentRepo,
                           InspectionRepository inspectionRepo, InvoiceRepository invoiceRepo,
                           TripRepository tripRepo, MaintenanceScheduleRepository maintRepo,
                           NotificationRepository notifRepo, FeedbackComplaintRepository feedbackRepo,
                           PasswordEncoder passwordEncoder) {
        this.branchRepo = branchRepo;
        this.userRepo = userRepo;
        this.catRepo = catRepo;
        this.vehicleRepo = vehicleRepo;
        this.docRepo = docRepo;
        this.bookingRepo = bookingRepo;
        this.agreementRepo = agreementRepo;
        this.paymentRepo = paymentRepo;
        this.inspectionRepo = inspectionRepo;
        this.invoiceRepo = invoiceRepo;
        this.tripRepo = tripRepo;
        this.maintRepo = maintRepo;
        this.notifRepo = notifRepo;
        this.feedbackRepo = feedbackRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (branchRepo.count() > 0) return;

        // 1. Seed 8 DriveEasy Branches (matching Assignment 2: "One of the 8 branches")
        Branch bPeshawar = branchRepo.save(new Branch("Hayatabad Main Hub", "Peshawar", "Phase 4, Hayatabad, Peshawar", "091-5812345"));
        Branch bIslamabad = branchRepo.save(new Branch("Blue Area Flagship", "Islamabad", "Jinnah Avenue, Blue Area, Islamabad", "051-2876543"));
        Branch bLahore = branchRepo.save(new Branch("Gulberg III Center", "Lahore", "MM Alam Road, Gulberg III, Lahore", "042-35751122"));
        Branch bKarachi = branchRepo.save(new Branch("Clifton Marine Drive", "Karachi", "Block 4, Clifton, Karachi", "021-35834455"));
        Branch bRawalpindi = branchRepo.save(new Branch("Saddar Express Desk", "Rawalpindi", "Bank Road, Saddar, Rawalpindi", "051-5567890"));
        Branch bMultan = branchRepo.save(new Branch("Cantt Station Hub", "Multan", "Abdali Road, Multan Cantt", "061-4512233"));
        Branch bFaisalabad = branchRepo.save(new Branch("D-Ground Mobility", "Faisalabad", "Peoples Colony, Faisalabad", "041-8543322"));
        Branch bQuetta = branchRepo.save(new Branch("Jinnah Road Desk", "Quetta", "Main Jinnah Road, Quetta", "081-2824455"));

        // 2. Seed Category Rate Configs (matching Assignment 3 Task 7 PKR rates)
        catRepo.save(new VehicleCategoryConfig("ECONOMY", 3000, 0, 10000, 400, 2500, 3000, "Fuel-efficient compact cars (No extra charges)"));
        catRepo.save(new VehicleCategoryConfig("SEDAN", 5000, 500, 15000, 600, 2500, 4000, "Comfortable city & highway sedans (+ PKR 500 standard tax)"));
        catRepo.save(new VehicleCategoryConfig("SUV", 8500, 1500, 25000, 900, 3000, 5000, "All-terrain 4x4 SUVs (+ PKR 1,500 mountain allowance)"));
        catRepo.save(new VehicleCategoryConfig("LUXURY", 16000, 3500, 40000, 1500, 4000, 7000, "Executive & VIP luxury cars (+ PKR 3,500 security fee)"));
        catRepo.save(new VehicleCategoryConfig("VAN", 11000, 2000, 25000, 1000, 3500, 5500, "12-seater family & corporate vans (+ PKR 2,000 group fee)"));

        String pass = passwordEncoder.encode("pass123");

        // 3. Seed Users across all 5 Roles
        Admin admin = userRepo.save(new Admin("Muhammad Kaif", "admin@driveeasy.pk", "0300-1111111", pass, "SUPER_ADMIN"));
        FleetManager fm = userRepo.save(new FleetManager("Bilal Afridi", "fleet@driveeasy.pk", "0301-2222222", pass, "North & Central Zone"));
        BranchStaff staff = userRepo.save(new BranchStaff("Sana Tariq", "staff@driveeasy.pk", "0302-3333333", pass, "STF-PEW-01", bPeshawar));
        Driver driver1 = userRepo.save(new Driver("Kamran Khan", "driver@driveeasy.pk", "0303-4444444", pass, "LTV-PEW-9981", bPeshawar));
        Driver driver2 = userRepo.save(new Driver("Tariq Mahmood", "driver2@driveeasy.pk", "0303-5555555", pass, "LTV-ISB-4421", bIslamabad));

        Customer cust1 = new Customer("Ayesha Siddiqui", "customer@driveeasy.pk", "0304-6666666", pass,
                "17301-5544332-2", "DL-KPK-20291", LocalDate.of(1998, 5, 14), LocalDate.of(2028, 12, 31));
        cust1.setVerified(true);
        cust1 = userRepo.save(cust1);

        Customer cust2 = new Customer("Hamza Yousaf", "hamza@driveeasy.pk", "0305-7777777", pass,
                "17301-9988776-1", "DL-KPK-10221", LocalDate.of(2007, 8, 20), LocalDate.of(2027, 6, 30)); // Under 21 for demo!
        cust2.setVerified(false);
        cust2 = userRepo.save(cust2);

        // Seed Documents
        Document d1 = new Document();
        d1.setCustomer(cust1);
        d1.setDocumentType("CNIC");
        d1.setDocumentNumber(cust1.getCnicNo());
        d1.setStatus(DocumentStatus.APPROVED);
        d1.setVerifiedBy(staff);
        docRepo.save(d1);

        Document d2 = new Document();
        d2.setCustomer(cust1);
        d2.setDocumentType("DRIVING_LICENSE");
        d2.setDocumentNumber(cust1.getLicenseNo());
        d2.setExpiryDate(cust1.getLicenseExpiryDate());
        d2.setStatus(DocumentStatus.APPROVED);
        d2.setVerifiedBy(staff);
        docRepo.save(d2);

        Document d3 = new Document();
        d3.setCustomer(cust2);
        d3.setDocumentType("CNIC");
        d3.setDocumentNumber(cust2.getCnicNo());
        d3.setStatus(DocumentStatus.PENDING);
        docRepo.save(d3);

        // 4. Seed 12 Vehicles across all 5 polymorphic subclasses & branches
        Vehicle v1 = makeVehicle("ECONOMY", "PEW-101", "Suzuki", "Alto VXL", 2023, "AUTOMATIC", 3000, 18500, 90, bPeshawar, 33.998, 71.434, "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?w=600");
        Vehicle v2 = makeVehicle("ECONOMY", "ISB-204", "Suzuki", "Cultus VXL", 2022, "MANUAL", 3200, 24000, 85, bIslamabad, 33.707, 73.049, "https://images.unsplash.com/photo-1541899481282-d53bffe3c35d?w=600");
        Vehicle v3 = makeVehicle("SEDAN", "PEW-305", "Toyota", "Corolla Altis 1.6", 2024, "AUTOMATIC", 5000, 14200, 100, bPeshawar, 34.001, 71.441, "https://images.unsplash.com/photo-1623869675781-80aa31012a5a?w=600");
        Vehicle v4 = makeVehicle("SEDAN", "LHR-412", "Honda", "Civic RS Turbo", 2024, "AUTOMATIC", 5800, 11000, 95, bLahore, 31.510, 74.348, "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600");
        Vehicle v5 = makeVehicle("SEDAN", "KHI-509", "Toyota", "Yaris ATIV", 2023, "AUTOMATIC", 4800, 29500, 80, bKarachi, 24.813, 67.029, "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?w=600");
        Vehicle v6 = makeVehicle("SUV", "ISB-610", "Toyota", "Fortuner Sigma 4", 2024, "AUTOMATIC", 8500, 19800, 90, bIslamabad, 33.712, 73.055, "https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?w=600");
        Vehicle v7 = makeVehicle("SUV", "PEW-702", "KIA", "Sportage AWD", 2023, "AUTOMATIC", 8200, 22400, 85, bPeshawar, 33.995, 71.430, "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600");
        Vehicle v8 = makeVehicle("LUXURY", "ISB-801", "Mercedes-Benz", "E-Class E200", 2024, "AUTOMATIC", 16000, 8200, 100, bIslamabad, 33.720, 73.060, "https://images.unsplash.com/photo-1618843479313-40f8afb4b4d8?w=600");
        Vehicle v9 = makeVehicle("LUXURY", "LHR-888", "BMW", "5 Series 520i", 2023, "AUTOMATIC", 16500, 12500, 95, bLahore, 31.520, 74.355, "https://images.unsplash.com/photo-1555215695-3004980ad54e?w=600");
        Vehicle v10 = makeVehicle("VAN", "PEW-910", "Toyota", "HiAce Grand Cabin", 2023, "MANUAL", 11000, 41000, 80, bPeshawar, 34.005, 71.450, "https://images.unsplash.com/photo-1570125909232-eb263c188f7e?w=600");
        Vehicle v11 = makeVehicle("SEDAN", "RWP-311", "Honda", "City Aspire", 2022, "AUTOMATIC", 4500, 35500, 75, bRawalpindi, 33.597, 73.051, "https://images.unsplash.com/photo-1580273916550-e323be2ae537?w=600");
        Vehicle v12 = makeVehicle("SUV", "MLT-622", "Hyundai", "Tucson Ultimate", 2023, "AUTOMATIC", 8000, 27000, 85, bMultan, 30.197, 71.470, "https://images.unsplash.com/photo-1568605117036-5fe5e7bab0b7?w=600");

        v11.setStatus(VehicleStatus.UNDER_MAINTENANCE);
        vehicleRepo.save(v11);

        // 5. Seed Sample Completed Booking + Invoice (so Dashboard has live revenue charts immediately!)
        Booking completedBooking = new Booking();
        completedBooking.setCustomer(cust1);
        completedBooking.setVehicle(v3);
        completedBooking.setPickupBranch(bPeshawar);
        completedBooking.setReturnBranch(bIslamabad);
        completedBooking.setDriver(driver1);
        completedBooking.setStartDate(LocalDate.now().minusDays(6));
        completedBooking.setEndDate(LocalDate.now().minusDays(3));
        completedBooking.setNeedDriver(true);
        completedBooking.setOneWayFee(4000);
        completedBooking.setEstimatedRent(27000);
        completedBooking.setSecurityDepositPaid(15000);
        completedBooking.setStatus(BookingStatus.COMPLETED);
        completedBooking.setPickupTime(LocalDateTime.now().minusDays(6));
        completedBooking.setActualReturnTime(LocalDateTime.now().minusDays(3));
        completedBooking = bookingRepo.save(completedBooking);

        Invoice inv1 = new Invoice();
        inv1.setInvoiceNumber("INV-DE-1001");
        inv1.setBooking(completedBooking);
        inv1.setRentalDays(3);
        inv1.setBaseRent(15500);
        inv1.setDriverCharges(7500);
        inv1.setOneWayFee(4000);
        inv1.setLateHours(0);
        inv1.setLateFine(0);
        inv1.setFuelShortfallCharge(0);
        inv1.setExtraKm(0);
        inv1.setExtraMileageCharge(0);
        inv1.setDamageCharge(0);
        inv1.setGrossTotal(27000);
        inv1.setDepositApplied(15000);
        inv1.setRefundAmount(0);
        inv1.setBalanceDue(12000);
        invoiceRepo.save(inv1);

        // 6. Seed Active Booking + Trip for Driver Demo
        Booking activeBooking = new Booking();
        activeBooking.setCustomer(cust1);
        activeBooking.setVehicle(v6);
        activeBooking.setPickupBranch(bIslamabad);
        activeBooking.setReturnBranch(bIslamabad);
        activeBooking.setDriver(driver1);
        activeBooking.setStartDate(LocalDate.now().minusDays(1));
        activeBooking.setEndDate(LocalDate.now().plusDays(2));
        activeBooking.setNeedDriver(true);
        activeBooking.setOneWayFee(0);
        activeBooking.setEstimatedRent(36000);
        activeBooking.setSecurityDepositPaid(25000);
        activeBooking.setStatus(BookingStatus.ACTIVE);
        activeBooking.setPickupTime(LocalDateTime.now().minusDays(1));
        activeBooking = bookingRepo.save(activeBooking);

        v6.setStatus(VehicleStatus.RENTED);
        vehicleRepo.save(v6);

        RentalAgreement ag = new RentalAgreement();
        ag.setBooking(activeBooking);
        ag.setTermsText("DriveEasy Rentals Standard Digital Agreement for Booking #" + activeBooking.getId());
        ag.setSigned(true);
        ag.setCustomerSignature("Ayesha Siddiqui");
        ag.setSignedAt(LocalDateTime.now().minusDays(1));
        agreementRepo.save(ag);

        Inspection pi = new Inspection();
        pi.setBooking(activeBooking);
        pi.setInspectionType("PICKUP");
        pi.setFuelLevel(90);
        pi.setOdometerKm(19800);
        pi.setConditionNotes("Clean exterior, spare tire present.");
        pi.setInspectedBy(staff);
        inspectionRepo.save(pi);

        Trip trip = new Trip();
        trip.setBooking(activeBooking);
        trip.setDriver(driver1);
        trip.setStatus(TripStatus.ON_TRIP);
        trip.setDriverNotes("Picked up customer from Blue Area Islamabad.");
        tripRepo.save(trip);

        // 7. Seed Maintenance Schedules (1 in progress, 1 due soon)
        MaintenanceSchedule m1 = new MaintenanceSchedule();
        m1.setVehicle(v11);
        m1.setServiceType("Full 35,000 km Service & Brake Pads");
        m1.setDueDate(LocalDate.now());
        m1.setDueMileageKm(35000);
        m1.setCost(18500);
        m1.setStatus(MaintenanceStatus.IN_PROGRESS);
        m1.setNotes("Front brake pads and engine oil replacement.");
        maintRepo.save(m1);

        MaintenanceSchedule m2 = new MaintenanceSchedule();
        m2.setVehicle(v10);
        m2.setServiceType("Engine Oil & Filter Change");
        m2.setDueDate(LocalDate.now().plusDays(3));
        m2.setDueMileageKm(41500);
        m2.setCost(9500);
        m2.setStatus(MaintenanceStatus.SCHEDULED);
        m2.setNotes("Upcoming routine maintenance.");
        maintRepo.save(m2);

        // 8. Seed Notifications & Feedback
        Notification n1 = new Notification();
        n1.setUser(cust1);
        n1.setType("RETURN_REMINDER");
        n1.setMessage("Reminder: Toyota Fortuner (ISB-610) is due for return on " + LocalDate.now().plusDays(2) + ".");
        notifRepo.save(n1);

        Notification n2 = new Notification();
        n2.setUser(fm);
        n2.setType("MAINTENANCE_DUE");
        n2.setMessage("Maintenance Alert: Toyota HiAce (PEW-910) service is due within 3 days.");
        notifRepo.save(n2);

        FeedbackComplaint fb = new FeedbackComplaint();
        fb.setCustomer(cust1);
        fb.setBooking(completedBooking);
        fb.setType("RATING");
        fb.setRating(5);
        fb.setSubject("Smooth Peshawar to Islamabad trip");
        fb.setMessage("Car was spotless and driver Kamran was very professional!");
        fb.setStatus("RESOLVED");
        feedbackRepo.save(fb);

        FeedbackComplaint comp = new FeedbackComplaint();
        comp.setCustomer(cust1);
        comp.setBooking(activeBooking);
        comp.setType("COMPLAINT");
        comp.setRating(3);
        comp.setSubject("AC cooling weak in rear seats");
        comp.setMessage("Rear AC vent takes a while to cool down during afternoon.");
        comp.setStatus("OPEN");
        feedbackRepo.save(comp);
    }

    private Vehicle makeVehicle(String category, String plate, String make, String model, int year,
                                String trans, double rate, int km, int fuel, Branch branch,
                                double lat, double lng, String photoUrl) {
        Vehicle v = VehicleFactory.createByCategory(category);
        v.setPlateNo(plate);
        v.setMake(make);
        v.setModel(model);
        v.setModelYear(year);
        v.setTransmission(trans);
        v.setDailyRate(rate);
        v.setMileageKm(km);
        v.setFuelLevel(fuel);
        v.setBranch(branch);
        v.setGpsLat(lat);
        v.setGpsLng(lng);
        v.setPhotoUrl(photoUrl);
        return vehicleRepo.save(v);
    }
}
