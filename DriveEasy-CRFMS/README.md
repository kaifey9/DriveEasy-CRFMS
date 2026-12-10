# DriveEasy Rentals — Car Rental & Fleet Management System (CRFMS)

**Student:** Muhammad Kaif (Roll No: 25P-0692, Section: BCS-3A)  
**Subject:** Software Design and Analysis (SDA)  
**Tech Stack:** Java 17, Spring Boot 3.2.5, Spring Data JPA, MySQL 8 (with optional H2 instant demo profile), Bootstrap 5, Chart.js.

---

## 1. How to Run the Project

### Option A: With MySQL (Recommended for Final Demo)
1. Ensure **MySQL Server** is running on `localhost:3306`.
2. Open `src/main/resources/application.properties` and update `spring.datasource.username` and `spring.datasource.password` to match your local MySQL credentials (default is `root` / `root`).
3. Run from terminal inside the `DriveEasy-CRFMS` folder:
   ```bash
   mvn spring-boot:run
   ```
   *(Or open `DriveEasy-CRFMS` in IntelliJ IDEA / Eclipse and run `CrfmsApplication.java`.)*
4. Open your browser at **http://localhost:8080**.
5. The database `driveeasy_crfms`, all tables, 8 Pakistani branches, 5 role accounts, 12 vehicles, sample bookings, trips, maintenance schedules, and invoices are created automatically on first launch!

### Option B: Instant Zero-Config Demo (H2 In-Memory Database)
If you want to run immediately without configuring MySQL:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Then open **http://localhost:8080**.

---

## 2. Demo Login Credentials (Password for all: `pass123`)

| Role | Email | Key Capabilities |
| :--- | :--- | :--- |
| **Admin** | `admin@driveeasy.pk` | Executive dashboard + CSV export, manage branches, user accounts, vehicle categories & rates |
| **Fleet Manager** | `fleet@driveeasy.pk` | Fleet CRUD, live GPS tracker, maintenance schedules & alerts, reports |
| **Branch Staff** | `staff@driveeasy.pk` | Approve/reject CNIC & licenses, blacklist customers, assign drivers, pickup & return inspections + billing |
| **Driver** | `driver@driveeasy.pk` | View assigned trips, start/complete/decline trips |
| **Customer (Verified)** | `customer@driveeasy.pk` | Search & book cars, pay simulated deposit, sign digital agreement, view invoices, rate & file complaints |
| **Customer (Under 21)** | `hamza@driveeasy.pk` | Demonstrates `CNICVerifier` blocking self-drive for customers under 21 or unverified |

---

## 3. Mapping of SDA Design Principles (Assignments 2 & 3) to Code

1. **Modularity (5 Packages matching Assignment 3 Task 2):**
   - `com.driveeasy.crfms.accounts` — `User`, `Customer`, `BranchStaff`, `Driver`, `FleetManager`, `Admin`, `Document`, `CNICVerifier`
   - `com.driveeasy.crfms.fleet` — `Vehicle`, `Economy`, `Sedan`, `SUV`, `Luxury`, `Van`, `VehicleFactory`, `GPSTracker`
   - `com.driveeasy.crfms.reservation` — `Branch`, `Booking`, `RentalAgreement`, `Trip`, `Notification`, `SMSAlert`, `BookingService`
   - `com.driveeasy.crfms.billing` — `Payment`, `Invoice`, `LateFineCalc`
   - `com.driveeasy.crfms.service` — `Inspection`, `MaintenanceSchedule`, `FeedbackComplaint`, `ReportMaker`
2. **Abstraction:** Abstract base classes `User` and `Vehicle`, plus focused interfaces (`EligibilityChecker`, `NotificationChannel`, `ReportExporter`).
3. **Inheritance:**
   - `User` (`@Inheritance(JOINED)`) -> `Customer`, `BranchStaff`, `Driver`, `FleetManager`, `Admin`
   - `Vehicle` (`@Inheritance(SINGLE_TABLE)`) -> `Economy`, `Sedan`, `SUV`, `Luxury`, `Van`
4. **Polymorphism:** `Vehicle.calculateRent(int days)` is overridden in all 5 vehicle subclasses with their specific PKR pricing rules from Assignment 3 Task 7.
5. **High Cohesion & Low Coupling:** Split monolithic `RentalManager` into dedicated services (`CNICVerifier`, `LateFineCalc`, `SMSAlert`, `ReportMaker`, `GPSTracker`), and kept `Booking` loosely coupled (no direct link to `MaintenanceSchedule` or `ReportMaker`).
6. **SOLID Principles:**
   - **S (Single Responsibility):** `CNICVerifier`, `LateFineCalc`, `SMSAlert`, `ReportMaker` each handle one domain responsibility.
   - **O (Open/Closed):** Adding a new vehicle category only requires a new `Vehicle` subclass overriding `calculateRent(days)`.
   - **L (Liskov Substitution):** Any `Vehicle` subclass is used interchangeably across `BookingService` and `LateFineCalc`.
   - **I (Interface Segregation):** Small single-purpose interfaces (`EligibilityChecker`, `NotificationChannel`, `ReportExporter`).
   - **D (Dependency Inversion):** Controllers and services depend on abstractions via constructor injection.
