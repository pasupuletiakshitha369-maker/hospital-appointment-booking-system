# Hospital Appointment Booking System

A console-based **Hospital Appointment Booking System** built with **Core Java 17**, **JDBC**, and **MySQL** using a clean layered architecture (`model`, `dao`, `service`, `exception`, `util`, `ui`, `test`) without any frameworks.

---

## Features by Role

### Admin
- Add new doctor accounts (with specialization) and remove existing doctors
- View all registered doctors
- View all hospital appointments
- Generate **Daily** and **Weekly (7-day)** appointment reports with status counts
- Export reports to **CSV** files (with proper comma/quote escaping)

### Doctor
- Create available future time slots
- View own created slots (available vs booked)
- View own scheduled appointments
- Mark own appointments as `COMPLETED`

### Patient
- Register a new account and log in with email & password (SHA-256 hashed)
- Search doctors by specialization
- View upcoming available slots for any doctor
- Book an appointment, view own appointments, reschedule atomically, or cancel an appointment

---

## Tech Stack

- **Language:** Java 17
- **Database:** MySQL 8+
- **Data Access:** JDBC (`PreparedStatement`, explicit `Connection` transactions)
- **Build & Testing:** Apache Maven, JUnit 5 (`junit-jupiter`)

---

## Setup Steps

1. **Create the database and load schema & sample data:**
   ```powershell
   mysql -u root -p < sql/schema.sql
   mysql -u root -p < sql/seed.sql
   ```
   *(Or run `sql/schema.sql` followed by `sql/seed.sql` inside MySQL Workbench.)*

2. **Configure database credentials:**
   Copy `src/main/resources/config.properties.example` to `src/main/resources/config.properties` and set your MySQL username and password:
   ```powershell
   Copy-Item src\main\resources\config.properties.example src\main\resources\config.properties
   ```
   Then edit `src/main/resources/config.properties`:
   ```properties
   db.url=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.username=root
   db.password=your_mysql_password
   ```

---

## How to Run the App and Tests

### Run the Console Application
```powershell
mvn compile
mvn exec:java "-Dexec.mainClass=com.hospital.ui.Main"
```
*(Or run `com.hospital.ui.Main` directly from IntelliJ IDEA, VS Code, or Eclipse.)*

### Run JUnit 5 Tests
```powershell
mvn test
```
To run only `BookingServiceTest`:
```powershell
mvn test -Dtest=BookingServiceTest
```

---

## Seed Login Accounts

| Role    | Email                   | Password     |
|---------|-------------------------|--------------|
| Admin   | `admin@hospital.com`    | `admin123`   |
| Doctor  | `dr.sharma@hospital.com`| `doctor123`  |
| Doctor  | `dr.patel@hospital.com` | `doctor123`  |
| Doctor  | `dr.nair@hospital.com`  | `doctor123`  |
| Patient | `rahul@example.com`     | `patient123` |
| Patient | `ananya@example.com`    | `patient123` |

---

## Database ER Diagram

```mermaid
erDiagram
    USERS {
        int id PK
        varchar name
        varchar email UK
        varchar password_hash
        enum role
    }
    DOCTORS {
        int id PK
        int user_id FK
        varchar specialization
    }
    SLOTS {
        int id PK
        int doctor_id FK
        date slot_date
        time start_time
        time end_time
        boolean is_booked
    }
    APPOINTMENTS {
        int id PK
        int patient_id FK
        int slot_id FK
        enum status
        timestamp created_at
    }

    USERS ||--o| DOCTORS : "has profile"
    DOCTORS ||--o{ SLOTS : "offers"
    USERS ||--o{ APPOINTMENTS : "books as patient"
    SLOTS ||--o{ APPOINTMENTS : "assigned to"
```

---

## Class Diagram

```mermaid
classDiagram
    class User {
        -int id
        -String name
        -String email
        -String passwordHash
        -String role
    }
    class Admin
    class Patient
    class Doctor {
        -int doctorId
        -String specialization
    }
    class Slot {
        -int id
        -int doctorId
        -LocalDate slotDate
        -LocalTime startTime
        -LocalTime endTime
        -boolean booked
    }
    class Appointment {
        -int id
        -int patientId
        -int slotId
        -String status
        -LocalDateTime createdAt
    }

    User <|-- Admin
    User <|-- Patient
    User <|-- Doctor

    class Main
    class AdminMenu
    class DoctorMenu
    class PatientMenu
    class AuthService
    class BookingService
    class ReportService
    class UserDAO
    class DoctorDAO
    class SlotDAO
    class AppointmentDAO
    class DBConnection

    Main --> AdminMenu
    Main --> DoctorMenu
    Main --> PatientMenu
    Main --> AuthService
    AdminMenu --> AuthService
    AdminMenu --> ReportService
    AdminMenu --> DoctorDAO
    AdminMenu --> AppointmentDAO
    DoctorMenu --> BookingService
    DoctorMenu --> SlotDAO
    DoctorMenu --> AppointmentDAO
    PatientMenu --> BookingService
    PatientMenu --> DoctorDAO
    PatientMenu --> SlotDAO
    PatientMenu --> AppointmentDAO
    AuthService --> UserDAO
    AuthService --> DoctorDAO
    BookingService --> SlotDAO
    BookingService --> AppointmentDAO
    ReportService --> AppointmentDAO
    UserDAO --> DBConnection
    DoctorDAO --> DBConnection
    SlotDAO --> DBConnection
    AppointmentDAO --> DBConnection
```

---

## Business Rules

1. **No double booking:** A slot marked `is_booked = TRUE` cannot be booked again (`SlotAlreadyBookedException`). Concurrent requests lock the slot row with `SELECT ... FOR UPDATE`.
2. **No past dates/times:** Doctors cannot create slots in the past, and patients cannot book or reschedule into past slots (`InvalidDateException`).
3. **No cancelling or rescheduling completed appointments:** Once marked `COMPLETED`, an appointment cannot be cancelled or rescheduled (`InvalidOperationException`).
4. **No overlapping patient bookings:** A patient cannot hold two active `BOOKED` appointments at the same date and overlapping time (`InvalidOperationException`).
5. **Atomic rescheduling & booking:** `bookAppointment`, `cancelAppointment`, and `rescheduleAppointment` execute inside a single JDBC transaction (`setAutoCommit(false)` / `commit()` / `rollback()`).
6. **Role ownership checks:** Patients can only cancel or reschedule their own appointments, and doctors can only mark their own appointments completed (`InvalidOperationException`).
7. **Duplicate slot prevention:** A composite `UNIQUE` constraint on `(doctor_id, slot_date, start_time, end_time)` prevents duplicate slots.
