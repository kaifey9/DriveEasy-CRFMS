package com.driveeasy.crfms.web;

import com.driveeasy.crfms.accounts.*;
import com.driveeasy.crfms.billing.*;
import com.driveeasy.crfms.config.AuthHelper;
import com.driveeasy.crfms.fleet.*;
import com.driveeasy.crfms.reservation.*;
import com.driveeasy.crfms.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Boundary/Control REST API matching Assignment 2 (RentalController).
 * Delegates domain logic to cohesive module services.
 */
@RestController
@RequestMapping("/api")
public class RentalController {

    private final AuthHelper auth;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepo;
    private final CustomerRepository customerRepo;
    private final DriverRepository driverRepo;
    private final BranchStaffRepository staffRepo;
    private final DocumentRepository docRepo;
    private final BranchRepository branchRepo;
    private final VehicleRepository vehicleRepo;
    private final VehicleCategoryConfigRepository catRepo;
    private final BookingRepository bookingRepo;
    private final RentalAgreementRepository agreementRepo;
    private final TripRepository tripRepo;
    private final InspectionRepository inspectionRepo;
    private final InvoiceRepository invoiceRepo;
    private final MaintenanceScheduleRepository maintRepo;
    private final NotificationRepository notifRepo;
    private final FeedbackComplaintRepository feedbackRepo;
    private final BookingService bookingService;
    private final GPSTracker gpsTracker;
    private final ReportExporter reportExporter;
    private final NotificationChannel notificationChannel;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public RentalController(AuthHelper auth, PasswordEncoder passwordEncoder,
                            UserRepository userRepo, CustomerRepository customerRepo,
                            DriverRepository driverRepo, BranchStaffRepository staffRepo,
                            DocumentRepository docRepo, BranchRepository branchRepo,
                            VehicleRepository vehicleRepo, VehicleCategoryConfigRepository catRepo,
                            BookingRepository bookingRepo, RentalAgreementRepository agreementRepo,
                            TripRepository tripRepo, InspectionRepository inspectionRepo,
                            InvoiceRepository invoiceRepo, MaintenanceScheduleRepository maintRepo,
                            NotificationRepository notifRepo, FeedbackComplaintRepository feedbackRepo,
                            BookingService bookingService, GPSTracker gpsTracker,
                            ReportExporter reportExporter, NotificationChannel notificationChannel) {
        this.auth = auth;
        this.passwordEncoder = passwordEncoder;
        this.userRepo = userRepo;
        this.customerRepo = customerRepo;
        this.driverRepo = driverRepo;
        this.staffRepo = staffRepo;
        this.docRepo = docRepo;
        this.branchRepo = branchRepo;
        this.vehicleRepo = vehicleRepo;
        this.catRepo = catRepo;
        this.bookingRepo = bookingRepo;
        this.agreementRepo = agreementRepo;
        this.tripRepo = tripRepo;
        this.inspectionRepo = inspectionRepo;
        this.invoiceRepo = invoiceRepo;
        this.maintRepo = maintRepo;
        this.notifRepo = notifRepo;
        this.feedbackRepo = feedbackRepo;
        this.bookingService = bookingService;
        this.gpsTracker = gpsTracker;
        this.reportExporter = reportExporter;
        this.notificationChannel = notificationChannel;
    }

    // ==================== 1. AUTH & ROLES ====================

    @PostMapping("/auth/signup")
    public Map<String, Object> signup(@RequestBody Map<String, String> body, HttpSession session) {
        String email = body.get("email");
        if (email == null || email.isBlank() || userRepo.existsByEmail(email.trim().toLowerCase())) {
            throw new IllegalArgumentException("Email is invalid or already registered.");
        }
        Customer c = new Customer();
        c.setName(body.getOrDefault("name", "Customer"));
        c.setEmail(email.trim().toLowerCase());
        c.setPhone(body.getOrDefault("phone", ""));
        c.setPasswordHash(passwordEncoder.encode(body.getOrDefault("password", "pass123")));
        c.setCnicNo(body.get("cnicNo"));
        c.setLicenseNo(body.get("licenseNo"));
        if (body.get("dateOfBirth") != null && !body.get("dateOfBirth").isBlank()) {
            c.setDateOfBirth(LocalDate.parse(body.get("dateOfBirth")));
        }
        if (body.get("licenseExpiryDate") != null && !body.get("licenseExpiryDate").isBlank()) {
            c.setLicenseExpiryDate(LocalDate.parse(body.get("licenseExpiryDate")));
        }
        c = userRepo.save(c);
        session.setAttribute(AuthHelper.SESSION_USER_ID, c.getId());
        return Map.of("user", c, "dashboardTitle", c.getDashboardTitle());
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body, HttpSession session) {
        String email = body.getOrDefault("email", "").trim().toLowerCase();
        String password = body.getOrDefault("password", "");
        User u = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));
        if (!passwordEncoder.matches(password, u.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }
        if (!u.isActive()) {
            throw new SecurityException("Account is deactivated. Contact Admin.");
        }
        session.setAttribute(AuthHelper.SESSION_USER_ID, u.getId());
        return Map.of("user", u, "dashboardTitle", u.getDashboardTitle());
    }

    @PostMapping("/auth/logout")
    public Map<String, String> logout(HttpSession session) {
        session.invalidate();
        return Map.of("status", "logged_out");
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(HttpSession session) {
        User u = auth.getCurrentUser(session);
        if (u == null) return Map.of("authenticated", false);
        long unread = notifRepo.countByUserIdAndReadFlagFalse(u.getId());
        return Map.of("authenticated", true, "user", u, "dashboardTitle", u.getDashboardTitle(), "unreadNotifications", unread);
    }

    // ==================== FILE UPLOAD (CNIC, License, Photos) ====================

    @PostMapping("/upload")
    public Map<String, String> uploadFile(@RequestParam("file") MultipartFile file, HttpSession session) throws IOException {
        auth.requireUser(session);
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_") : "file.png";
        String filename = System.currentTimeMillis() + "_" + original;
        Files.copy(file.getInputStream(), dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        return Map.of("url", "/uploads/" + filename);
    }

    // ==================== 2. ADMIN (Branches, Users, Categories & Rates) ====================

    @GetMapping("/branches")
    public List<Branch> getBranches() {
        return branchRepo.findAll();
    }

    @PostMapping("/admin/branches")
    public Branch saveBranch(@RequestBody Branch branch, HttpSession session) {
        auth.requireRole(session, Role.ADMIN);
        return branchRepo.save(branch);
    }

    @DeleteMapping("/admin/branches/{id}")
    public Map<String, String> deleteBranch(@PathVariable Long id, HttpSession session) {
        auth.requireRole(session, Role.ADMIN);
        branchRepo.deleteById(id);
        return Map.of("status", "deleted");
    }

    @GetMapping("/admin/users")
    public List<User> listUsers(HttpSession session) {
        auth.requireRole(session, Role.ADMIN, Role.BRANCH_STAFF);
        return userRepo.findAll();
    }

    @PostMapping("/admin/users")
    public User createUser(@RequestBody Map<String, String> body, HttpSession session) {
        auth.requireRole(session, Role.ADMIN);
        String email = body.get("email").trim().toLowerCase();
        if (userRepo.existsByEmail(email)) throw new IllegalArgumentException("Email already exists.");
        Role role = Role.valueOf(body.getOrDefault("role", "CUSTOMER").toUpperCase());
        String pass = passwordEncoder.encode(body.getOrDefault("password", "pass123"));
        Branch branch = body.get("branchId") != null && !body.get("branchId").isBlank()
                ? branchRepo.findById(Long.parseLong(body.get("branchId"))).orElse(null) : null;

        User u = switch (role) {
            case ADMIN -> new Admin(body.get("name"), email, body.get("phone"), pass, "SUPER_ADMIN");
            case FLEET_MANAGER -> new FleetManager(body.get("name"), email, body.get("phone"), pass, body.getOrDefault("zoneName", "All Zones"));
            case BRANCH_STAFF -> new BranchStaff(body.get("name"), email, body.get("phone"), pass, "STF-" + (System.currentTimeMillis() % 1000), branch);
            case DRIVER -> new Driver(body.get("name"), email, body.get("phone"), pass, body.getOrDefault("licenseNo", "LTV-NEW"), branch);
            case CUSTOMER -> new Customer(body.get("name"), email, body.get("phone"), pass, body.get("cnicNo"), body.get("licenseNo"),
                    LocalDate.of(1996, 1, 1), LocalDate.now().plusYears(3));
        };
        return userRepo.save(u);
    }

    @PatchMapping("/admin/users/{id}/toggle-active")
    public User toggleUserActive(@PathVariable Long id, HttpSession session) {
        auth.requireRole(session, Role.ADMIN);
        User u = userRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found."));
        u.setActive(!u.isActive());
        return userRepo.save(u);
    }

    @GetMapping("/categories")
    public List<VehicleCategoryConfig> getCategories() {
        return catRepo.findAll();
    }

    @PutMapping("/admin/categories/{id}")
    public VehicleCategoryConfig updateCategory(@PathVariable Long id, @RequestBody VehicleCategoryConfig body, HttpSession session) {
        auth.requireRole(session, Role.ADMIN);
        VehicleCategoryConfig cfg = catRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Category not found."));
        cfg.setBaseDailyRate(body.getBaseDailyRate());
        cfg.setExtraCategoryFee(body.getExtraCategoryFee());
        cfg.setSecurityDeposit(body.getSecurityDeposit());
        cfg.setLateFinePerHour(body.getLateFinePerHour());
        cfg.setDriverDailyCharge(body.getDriverDailyCharge());
        cfg.setOneWayDropoffFee(body.getOneWayDropoffFee());
        cfg.setDescription(body.getDescription());
        return catRepo.save(cfg);
    }

    // ==================== 3. CUSTOMER VERIFICATION & BLACKLIST ====================

    @GetMapping("/documents")
    public List<Document> listDocuments(HttpSession session) {
        User u = auth.requireUser(session);
        if (u.getRole() == Role.CUSTOMER) {
            return docRepo.findByCustomerId(u.getId());
        }
        return docRepo.findAll();
    }

    @PostMapping("/documents")
    public Document uploadDocument(@RequestBody Map<String, String> body, HttpSession session) {
        User u = auth.requireRole(session, Role.CUSTOMER);
        Customer c = customerRepo.findById(u.getId()).orElseThrow();
        Document doc = new Document();
        doc.setCustomer(c);
        doc.setDocumentType(body.get("documentType")); // CNIC or DRIVING_LICENSE
        doc.setDocumentNumber(body.get("documentNumber"));
        doc.setFilePath(body.get("filePath"));
        if (body.get("expiryDate") != null && !body.get("expiryDate").isBlank()) {
            LocalDate exp = LocalDate.parse(body.get("expiryDate"));
            doc.setExpiryDate(exp);
            if ("DRIVING_LICENSE".equalsIgnoreCase(doc.getDocumentType())) {
                c.setLicenseNo(doc.getDocumentNumber());
                c.setLicenseExpiryDate(exp);
                customerRepo.save(c);
            }
        }
        if ("CNIC".equalsIgnoreCase(doc.getDocumentType())) {
            c.setCnicNo(doc.getDocumentNumber());
            customerRepo.save(c);
        }
        doc.setStatus(DocumentStatus.PENDING);
        return docRepo.save(doc);
    }

    @PatchMapping("/documents/{id}/review")
    public Document reviewDocument(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        User u = auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN);
        Document doc = docRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Document not found."));
        DocumentStatus newStatus = DocumentStatus.valueOf(body.get("status").toUpperCase());
        doc.setStatus(newStatus);
        doc.setStaffRemarks(body.get("remarks"));
        if (u instanceof BranchStaff bs) {
            doc.setVerifiedBy(bs);
        }
        doc = docRepo.save(doc);

        Customer c = doc.getCustomer();
        if (newStatus == DocumentStatus.APPROVED && "CNIC".equalsIgnoreCase(doc.getDocumentType())) {
            c.setVerified(true);
            customerRepo.save(c);
        }
        notificationChannel.sendAlert(c, "DOC_VERIFIED",
                "Your " + doc.getDocumentType() + " (" + doc.getDocumentNumber() + ") was " + newStatus +
                        (doc.getStaffRemarks() != null && !doc.getStaffRemarks().isBlank() ? ". Remarks: " + doc.getStaffRemarks() : ""));
        return doc;
    }

    @PatchMapping("/customers/{id}/blacklist")
    public Customer toggleBlacklist(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpSession session) {
        auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN);
        Customer c = customerRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        boolean bl = Boolean.parseBoolean(String.valueOf(body.getOrDefault("blacklisted", !c.isBlacklisted())));
        c.setBlacklisted(bl);
        c.setBlacklistReason(String.valueOf(body.getOrDefault("reason", "")));
        return customerRepo.save(c);
    }

    // ==================== 4. FLEET MANAGEMENT ====================

    @GetMapping("/vehicles")
    public List<Vehicle> listVehicles() {
        return vehicleRepo.findAll();
    }

    @GetMapping("/vehicles/{id}/gps")
    public Map<String, Object> vehicleGps(@PathVariable Long id, HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN, Role.BRANCH_STAFF);
        return gpsTracker.getLiveLocation(id);
    }

    @PostMapping("/fleet/vehicles")
    public Vehicle addVehicle(@RequestBody Map<String, Object> body, HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN);
        String plate = String.valueOf(body.get("plateNo")).trim().toUpperCase();
        if (vehicleRepo.existsByPlateNo(plate)) {
            throw new IllegalArgumentException("Plate number " + plate + " already exists.");
        }
        String category = String.valueOf(body.getOrDefault("category", "ECONOMY"));
        Vehicle v = VehicleFactory.createByCategory(category);
        v.setPlateNo(plate);
        v.setMake(String.valueOf(body.get("make")));
        v.setModel(String.valueOf(body.get("model")));
        v.setModelYear(Integer.parseInt(String.valueOf(body.getOrDefault("modelYear", 2024))));
        v.setTransmission(String.valueOf(body.getOrDefault("transmission", "AUTOMATIC")).toUpperCase());
        v.setDailyRate(Double.parseDouble(String.valueOf(body.getOrDefault("dailyRate", 5000))));
        v.setMileageKm(Integer.parseInt(String.valueOf(body.getOrDefault("mileageKm", 0))));
        v.setFuelLevel(Integer.parseInt(String.valueOf(body.getOrDefault("fuelLevel", 100))));
        v.setPhotoUrl(String.valueOf(body.getOrDefault("photoUrl", "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?w=600")));
        Long branchId = Long.parseLong(String.valueOf(body.get("branchId")));
        v.setBranch(branchRepo.findById(branchId).orElseThrow(() -> new IllegalArgumentException("Branch not found.")));
        v.setGpsLat(33.70 + Math.random() * 0.3);
        v.setGpsLng(71.40 + Math.random() * 1.5);
        return vehicleRepo.save(v);
    }

    @PutMapping("/fleet/vehicles/{id}")
    public Vehicle editVehicle(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN);
        Vehicle v = vehicleRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));
        if (body.get("dailyRate") != null) v.setDailyRate(Double.parseDouble(String.valueOf(body.get("dailyRate"))));
        if (body.get("transmission") != null) v.setTransmission(String.valueOf(body.get("transmission")).toUpperCase());
        if (body.get("mileageKm") != null) v.setMileageKm(Integer.parseInt(String.valueOf(body.get("mileageKm"))));
        if (body.get("fuelLevel") != null) v.setFuelLevel(Integer.parseInt(String.valueOf(body.get("fuelLevel"))));
        if (body.get("photoUrl") != null) v.setPhotoUrl(String.valueOf(body.get("photoUrl")));
        if (body.get("status") != null) v.setStatus(VehicleStatus.valueOf(String.valueOf(body.get("status")).toUpperCase()));
        if (body.get("branchId") != null) {
            Long branchId = Long.parseLong(String.valueOf(body.get("branchId")));
            v.setBranch(branchRepo.findById(branchId).orElse(v.getBranch()));
        }
        return vehicleRepo.save(v);
    }

    @DeleteMapping("/fleet/vehicles/{id}")
    public Map<String, String> removeVehicle(@PathVariable Long id, HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN);
        vehicleRepo.deleteById(id);
        return Map.of("status", "deleted");
    }

    // ==================== 5. SEARCH & BOOKING ====================

    @GetMapping("/vehicles/search")
    public List<Vehicle> searchVehicles(@RequestParam(required = false) String city,
                                        @RequestParam(required = false) Long branchId,
                                        @RequestParam(required = false) String startDate,
                                        @RequestParam(required = false) String endDate,
                                        @RequestParam(required = false) String category,
                                        @RequestParam(required = false) Double maxPrice,
                                        @RequestParam(required = false) String transmission) {
        LocalDate s = (startDate != null && !startDate.isBlank()) ? LocalDate.parse(startDate) : null;
        LocalDate e = (endDate != null && !endDate.isBlank()) ? LocalDate.parse(endDate) : null;
        return bookingService.searchAvailableVehicles(city, branchId, s, e, category, maxPrice, transmission);
    }

    @GetMapping("/bookings")
    public List<Booking> listBookings(HttpSession session) {
        User u = auth.requireUser(session);
        if (u.getRole() == Role.CUSTOMER) {
            return bookingRepo.findByCustomerIdOrderByCreatedAtDesc(u.getId());
        }
        return bookingRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/bookings")
    public Map<String, Object> createBooking(@RequestBody Map<String, Object> body, HttpSession session) {
        User u = auth.requireRole(session, Role.CUSTOMER);
        Customer customer = customerRepo.findById(u.getId()).orElseThrow();
        Long vehicleId = Long.parseLong(String.valueOf(body.get("vehicleId")));
        Long returnBranchId = body.get("returnBranchId") != null && !String.valueOf(body.get("returnBranchId")).isBlank()
                ? Long.parseLong(String.valueOf(body.get("returnBranchId"))) : null;
        LocalDate start = LocalDate.parse(String.valueOf(body.get("startDate")));
        LocalDate end = LocalDate.parse(String.valueOf(body.get("endDate")));
        boolean needDriver = Boolean.parseBoolean(String.valueOf(body.getOrDefault("needDriver", false)));
        String paymentMethod = String.valueOf(body.getOrDefault("paymentMethod", "CARD_SIMULATED"));
        return bookingService.createBooking(customer, vehicleId, returnBranchId, start, end, needDriver, paymentMethod);
    }

    @PostMapping("/bookings/{id}/cancel")
    public Booking cancelBooking(@PathVariable Long id, HttpSession session) {
        User u = auth.requireUser(session);
        return bookingService.cancelBooking(id, u);
    }

    // ==================== 6. DRIVER MANAGEMENT ====================

    @GetMapping("/drivers/available")
    public List<Driver> availableDrivers(@RequestParam(required = false) String startDate,
                                         @RequestParam(required = false) String endDate,
                                         HttpSession session) {
        auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN, Role.FLEET_MANAGER);
        List<Driver> drivers = driverRepo.findByAvailableTrue();
        if (startDate != null && !startDate.isBlank() && endDate != null && !endDate.isBlank()) {
            List<Long> busy = bookingRepo.findBusyDriverIds(LocalDate.parse(startDate), LocalDate.parse(endDate));
            return drivers.stream().filter(d -> !busy.contains(d.getId())).toList();
        }
        return drivers;
    }

    @PostMapping("/bookings/{id}/assign-driver")
    public Trip assignDriver(@PathVariable Long id, @RequestBody Map<String, Long> body, HttpSession session) {
        auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN);
        return bookingService.assignDriver(id, body.get("driverId"));
    }

    @GetMapping("/trips")
    public List<Trip> listTrips(HttpSession session) {
        User u = auth.requireUser(session);
        if (u.getRole() == Role.DRIVER) {
            return tripRepo.findByDriverIdOrderByUpdatedAtDesc(u.getId());
        }
        return tripRepo.findAll();
    }

    @PatchMapping("/trips/{id}/status")
    public Trip updateTripStatus(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        User u = auth.requireRole(session, Role.DRIVER, Role.BRANCH_STAFF, Role.ADMIN);
        Trip trip = tripRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Trip not found."));
        if (u.getRole() == Role.DRIVER && (trip.getDriver() == null || !trip.getDriver().getId().equals(u.getId()))) {
            throw new SecurityException("This trip is not assigned to you.");
        }
        TripStatus newStatus = TripStatus.valueOf(body.get("status").toUpperCase());
        trip.setStatus(newStatus);
        if (newStatus == TripStatus.NOT_ASSIGNED) {
            trip.setDriver(null);
            Booking b = trip.getBooking();
            b.setDriver(null);
            bookingRepo.save(b);
        }
        trip.setDriverNotes(body.getOrDefault("notes", trip.getDriverNotes()));
        trip.setUpdatedAt(LocalDateTime.now());
        return tripRepo.save(trip);
    }

    // ==================== 7. PICKUP & DIGITAL AGREEMENT ====================

    @GetMapping("/bookings/{id}/agreement")
    public RentalAgreement getAgreement(@PathVariable Long id, HttpSession session) {
        auth.requireUser(session);
        return agreementRepo.findByBookingId(id).orElseThrow(() -> new IllegalArgumentException("Agreement not found."));
    }

    @PostMapping("/bookings/{id}/agreement/sign")
    public RentalAgreement signAgreement(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        User u = auth.requireRole(session, Role.CUSTOMER, Role.BRANCH_STAFF);
        RentalAgreement ag = agreementRepo.findByBookingId(id).orElseThrow(() -> new IllegalArgumentException("Agreement not found."));
        ag.setSigned(true);
        ag.setCustomerSignature(body.getOrDefault("signature", u.getName()));
        ag.setSignedAt(LocalDateTime.now());
        return agreementRepo.save(ag);
    }

    @PostMapping("/bookings/{id}/pickup")
    public Map<String, Object> processPickup(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpSession session) {
        User u = auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN);
        BranchStaff staff = (u instanceof BranchStaff bs) ? bs : staffRepo.findAll().stream().findFirst().orElse(null);
        int fuel = Integer.parseInt(String.valueOf(body.getOrDefault("fuelLevel", 100)));
        int odometer = Integer.parseInt(String.valueOf(body.getOrDefault("odometerKm", 10000)));
        String photoUrl = String.valueOf(body.getOrDefault("photoUrl", ""));
        String notes = String.valueOf(body.getOrDefault("conditionNotes", "Verified at pickup"));
        return bookingService.processPickup(id, staff, fuel, odometer, photoUrl, notes);
    }

    // ==================== 8. RETURN & BILLING ====================

    @PostMapping("/bookings/{id}/return")
    public Map<String, Object> processReturn(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpSession session) {
        User u = auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN);
        BranchStaff staff = (u instanceof BranchStaff bs) ? bs : staffRepo.findAll().stream().findFirst().orElse(null);
        int fuel = Integer.parseInt(String.valueOf(body.getOrDefault("fuelLevel", 100)));
        int odometer = Integer.parseInt(String.valueOf(body.getOrDefault("odometerKm", 10500)));
        String photoUrl = String.valueOf(body.getOrDefault("photoUrl", ""));
        String notes = String.valueOf(body.getOrDefault("conditionNotes", "Returned in good condition"));
        double damageCost = Double.parseDouble(String.valueOf(body.getOrDefault("damageCost", 0)));
        long lateHours = Long.parseLong(String.valueOf(body.getOrDefault("lateHours", 0)));
        return bookingService.processReturnAndBilling(id, staff, fuel, odometer, photoUrl, notes, damageCost, lateHours);
    }

    @GetMapping("/bookings/{id}/invoice")
    public Invoice getInvoice(@PathVariable Long id, HttpSession session) {
        auth.requireUser(session);
        return invoiceRepo.findByBookingId(id).orElseThrow(() -> new IllegalArgumentException("Invoice not generated yet."));
    }

    @GetMapping("/bookings/{id}/inspections")
    public List<Inspection> getInspections(@PathVariable Long id, HttpSession session) {
        auth.requireUser(session);
        return inspectionRepo.findByBookingId(id);
    }

    // ==================== 9. MAINTENANCE ====================

    @GetMapping("/maintenance")
    public List<MaintenanceSchedule> listMaintenance(HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN, Role.BRANCH_STAFF);
        return maintRepo.findAll();
    }

    @PostMapping("/maintenance")
    public MaintenanceSchedule scheduleMaintenance(@RequestBody Map<String, Object> body, HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN);
        Long vehicleId = Long.parseLong(String.valueOf(body.get("vehicleId")));
        Vehicle v = vehicleRepo.findById(vehicleId).orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));

        MaintenanceSchedule ms = new MaintenanceSchedule();
        ms.setVehicle(v);
        ms.setServiceType(String.valueOf(body.get("serviceType")));
        if (body.get("dueDate") != null && !String.valueOf(body.get("dueDate")).isBlank()) {
            ms.setDueDate(LocalDate.parse(String.valueOf(body.get("dueDate"))));
        }
        if (body.get("dueMileageKm") != null && !String.valueOf(body.get("dueMileageKm")).isBlank()) {
            ms.setDueMileageKm(Integer.parseInt(String.valueOf(body.get("dueMileageKm"))));
        }
        ms.setCost(Double.parseDouble(String.valueOf(body.getOrDefault("cost", 0))));
        ms.setNotes(String.valueOf(body.getOrDefault("notes", "")));

        boolean markUnderMaintNow = Boolean.parseBoolean(String.valueOf(body.getOrDefault("putInMaintenanceNow", true)));
        if (markUnderMaintNow) {
            ms.setStatus(MaintenanceStatus.IN_PROGRESS);
            v.setStatus(VehicleStatus.UNDER_MAINTENANCE);
            vehicleRepo.save(v);
        } else {
            ms.setStatus(MaintenanceStatus.SCHEDULED);
        }
        ms = maintRepo.save(ms);
        bookingService.checkMaintenanceAndLateAlerts();
        return ms;
    }

    @PatchMapping("/maintenance/{id}/complete")
    public MaintenanceSchedule completeMaintenance(@PathVariable Long id, HttpSession session) {
        auth.requireRole(session, Role.FLEET_MANAGER, Role.ADMIN);
        MaintenanceSchedule ms = maintRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Maintenance record not found."));
        ms.setStatus(MaintenanceStatus.COMPLETED);
        ms.setCompletedAt(LocalDateTime.now());
        ms = maintRepo.save(ms);

        Vehicle v = ms.getVehicle();
        if (v.getStatus() == VehicleStatus.UNDER_MAINTENANCE) {
            v.setStatus(VehicleStatus.AVAILABLE);
            vehicleRepo.save(v);
        }
        return ms;
    }

    // ==================== 10. NOTIFICATIONS ====================

    @GetMapping("/notifications")
    public List<Notification> getNotifications(HttpSession session) {
        User u = auth.requireUser(session);
        return notifRepo.findByUserIdOrderByCreatedAtDesc(u.getId());
    }

    @PatchMapping("/notifications/{id}/read")
    public Notification markRead(@PathVariable Long id, HttpSession session) {
        auth.requireUser(session);
        Notification n = notifRepo.findById(id).orElseThrow();
        n.setReadFlag(true);
        return notifRepo.save(n);
    }

    // ==================== 11. FEEDBACK & COMPLAINTS ====================

    @GetMapping("/feedback")
    public List<FeedbackComplaint> listFeedback(HttpSession session) {
        User u = auth.requireUser(session);
        if (u.getRole() == Role.CUSTOMER) {
            return feedbackRepo.findByCustomerIdOrderByCreatedAtDesc(u.getId());
        }
        return feedbackRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/feedback")
    public FeedbackComplaint submitFeedback(@RequestBody Map<String, Object> body, HttpSession session) {
        User u = auth.requireRole(session, Role.CUSTOMER);
        Customer c = customerRepo.findById(u.getId()).orElseThrow();
        FeedbackComplaint fc = new FeedbackComplaint();
        fc.setCustomer(c);
        if (body.get("bookingId") != null && !String.valueOf(body.get("bookingId")).isBlank()) {
            Long bid = Long.parseLong(String.valueOf(body.get("bookingId")));
            fc.setBooking(bookingRepo.findById(bid).orElse(null));
        }
        fc.setType(String.valueOf(body.getOrDefault("type", "RATING")).toUpperCase());
        if (body.get("rating") != null && !String.valueOf(body.get("rating")).isBlank()) {
            fc.setRating(Integer.parseInt(String.valueOf(body.get("rating"))));
        }
        fc.setSubject(String.valueOf(body.get("subject")));
        fc.setMessage(String.valueOf(body.get("message")));
        fc.setStatus("RATING".equals(fc.getType()) ? "RESOLVED" : "OPEN");
        return feedbackRepo.save(fc);
    }

    @PatchMapping("/feedback/{id}/resolve")
    public FeedbackComplaint resolveComplaint(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        auth.requireRole(session, Role.BRANCH_STAFF, Role.ADMIN);
        FeedbackComplaint fc = feedbackRepo.findById(id).orElseThrow();
        fc.setStatus("RESOLVED");
        fc.setResolutionNotes(body.getOrDefault("resolutionNotes", "Resolved by staff."));
        notificationChannel.sendAlert(fc.getCustomer(), "COMPLAINT_RESOLVED",
                "Your complaint '" + fc.getSubject() + "' has been resolved: " + fc.getResolutionNotes());
        return feedbackRepo.save(fc);
    }

    // ==================== 12. DASHBOARDS & CSV REPORTS ====================

    @GetMapping("/reports/dashboard")
    public Map<String, Object> getDashboard(HttpSession session) {
        auth.requireRole(session, Role.ADMIN, Role.FLEET_MANAGER, Role.BRANCH_STAFF);
        return reportExporter.buildExecutiveDashboard();
    }

    @GetMapping("/reports/export/revenue")
    public ResponseEntity<String> exportRevenue(HttpSession session) {
        auth.requireRole(session, Role.ADMIN, Role.FLEET_MANAGER);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=driveeasy_revenue_report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(reportExporter.exportRevenueCsv());
    }

    @GetMapping("/reports/export/fleet")
    public ResponseEntity<String> exportFleet(HttpSession session) {
        auth.requireRole(session, Role.ADMIN, Role.FLEET_MANAGER);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=driveeasy_fleet_report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(reportExporter.exportFleetUsageCsv());
    }
}
