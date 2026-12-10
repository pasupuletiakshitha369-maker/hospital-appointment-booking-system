# Phase Notes (Phases 1 to 4)

Short revision notes covering each class, SQL query, and common interview questions for the Hospital Appointment Booking System.

---

## Phase 1: Project Setup & Database

### Classes & Files
- **`pom.xml`**: Configures Java 17, MySQL JDBC driver (`mysql-connector-j`), and JUnit 5 (`junit-jupiter`).
- **`config.properties`**: Holds `db.url`, `db.username`, and `db.password` outside code.
- **`DBConnection`**: Loads `config.properties` once in a `static` block and provides `getConnection()` via `DriverManager`.

### SQL Queries
- **`sql/schema.sql`**: Creates `hospital_db` and 4 tables (`users`, `doctors`, `slots`, `appointments`) with foreign keys (`ON DELETE CASCADE`), `UNIQUE (doctor_id, slot_date, start_time, end_time)` on `slots`, and `INDEX idx_slot_date_doctor (slot_date, doctor_id)`.
- **`sql/seed.sql`**: Inserts sample Admin, Doctors, Patients (with SHA-256 password hashes), past/future slots, and sample appointments.
- **`DBConnection.main`**: `SELECT COUNT(*) AS total_users FROM users` checks that the connection and tables work.

### Interview Questions
1. Why keep DB credentials in `config.properties` instead of Java code?
2. Why drop tables in reverse dependency order and use `ON DELETE CASCADE`?
3. Why does `slots` have a `UNIQUE` constraint on `(doctor_id, slot_date, start_time, end_time)` while `appointments.slot_id` is not unique?

---

## Phase 2: Model Classes

### Classes
- **`User`** (base class): Holds common `private` fields (`id`, `name`, `email`, `passwordHash`, `role`) with getters/setters.
- **`Admin`**, **`Patient`**: Extend `User` and set `role` to `"ADMIN"` / `"PATIENT"`.
- **`Doctor`**: Extends `User` (which stores `users.id`) and adds `doctorId` (`doctors.id`) and `specialization`.
- **`Slot`**: Maps to `slots` (`id`, `doctorId`, `slotDate`, `startTime`, `endTime`, `booked`).
- **`Appointment`**: Maps to `appointments` (`id`, `patientId`, `slotId`, `status`, `createdAt`) plus optional joined display fields (`patientName`, `doctorName`, `specialization`, `slotDate`, `startTime`, `endTime`).

### SQL Queries
- None in Phase 2 (pure Java POJOs).

### Interview Questions
1. Why make fields `private` with getters/setters (encapsulation)?
2. How does `Doctor extends User` work and what does `super(...)` do?
3. Why override `toString()` in subclasses and which OOP concept does that demonstrate?

---

## Phase 3: DAO Layer (JDBC)

### Classes & Key SQL Queries
- **`UserDAO`**:
  - `createUser`: `INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)`
  - `findByEmail` / `findById`: `SELECT id, name, email, password_hash, role FROM users WHERE ...`
  - `emailExists`: `SELECT 1 FROM users WHERE email = ?`
  - `deleteUser`: `DELETE FROM users WHERE id = ?`
- **`DoctorDAO`**:
  - `addDoctor`: Inserts into `users` and `doctors` (`INSERT INTO doctors (user_id, specialization) VALUES (?, ?)`) in one transaction.
  - `removeDoctor`: Looks up `user_id` (`SELECT user_id FROM doctors WHERE id = ?`) and deletes from `users` so both rows cascade-delete.
  - `findByDoctorId` / `findByUserId` / `findAllDoctors` / `findBySpecialization`: `JOIN`s `doctors` and `users` (with `LOWER(d.specialization) LIKE LOWER(?)` for search).
- **`SlotDAO`**:
  - `addSlot`: `INSERT INTO slots (doctor_id, slot_date, start_time, end_time, is_booked) VALUES (?, ?, ?, ?, ?)`
  - `findByIdForUpdate`: `SELECT ... FROM slots WHERE id = ? FOR UPDATE` (locks row in a transaction).
  - `findAvailableSlotsByDoctor`: Filters `is_booked = FALSE` and upcoming date/time (`CURDATE()`, `CURTIME()`).
  - `updateSlotBookedStatus`: `UPDATE slots SET is_booked = ? WHERE id = ?`
  - `existsDuplicateSlot`: `SELECT 1 FROM slots WHERE doctor_id = ? AND slot_date = ? AND start_time = ? AND end_time = ?`
- **`AppointmentDAO`**:
  - `createAppointment`: `INSERT INTO appointments (patient_id, slot_id, status) VALUES (?, ?, ?)`
  - `BASE_SELECT_SQL`: Joins `appointments`, `users` (patient), `slots`, `doctors`, and `users` (doctor) for `findById`, `findByPatientId`, `findByDoctorId`, `findAll`, `findByDate`, `findByDateRange`.
  - `updateStatus`: `UPDATE appointments SET status = ? WHERE id = ?`
  - `updateSlot`: `UPDATE appointments SET slot_id = ? WHERE id = ?`
  - `hasPatientAppointmentAtTime`: Checks active `'BOOKED'` appointments on the same date with overlapping time (`s.start_time < ? AND s.end_time > ?`), excluding an appointment ID during rescheduling.

### Interview Questions
1. Why use `PreparedStatement` instead of string concatenation?
2. Why overload DAO methods with a `Connection` parameter?
3. How does `SELECT ... FOR UPDATE` prevent double booking?

---

## Phase 4: Custom Exceptions & `BookingService`

### Classes
- **Exceptions (`com.hospital.exception`)**:
  - `SlotAlreadyBookedException`: Slot is already booked.
  - `InvalidDateException`: Past date/time or end time not after start time.
  - `AppointmentNotFoundException`: Appointment ID does not exist.
  - `InvalidOperationException`: Rule violations (e.g., cancelling a `COMPLETED` appointment, overlapping patient booking, wrong user).
- **`BookingService`**:
  - `addSlot`: Validates future date/time, `endTime > startTime`, and duplicate slots.
  - `bookAppointment`: Atomically locks slot, checks rules, marks slot booked, and inserts `BOOKED` appointment.
  - `cancelAppointment`: Atomically validates status, marks appointment `CANCELLED`, and frees the slot.
  - `rescheduleAppointment`: Atomically locks old and new slots, checks rules on the new slot, frees old slot, books new slot, and updates `appointments.slot_id`.
  - `markCompleted`: Validates appointment exists and isn't `CANCELLED`/`COMPLETED`, then sets status to `COMPLETED`.

### SQL Queries Used
- Uses the Phase 3 DAO `PreparedStatement` queries inside transactions (`SlotDAO.findByIdForUpdate`, `SlotDAO.updateSlotBookedStatus`, `AppointmentDAO.createAppointment`, `AppointmentDAO.findById`, `AppointmentDAO.updateStatus`, `AppointmentDAO.updateSlot`, `AppointmentDAO.hasPatientAppointmentAtTime`).

### Interview Questions
1. Why must `bookAppointment` and `rescheduleAppointment` run inside a JDBC transaction (`setAutoCommit(false)`, `commit()`, `rollback()`)?
2. Why should we restore `conn.setAutoCommit(true)` and close the `Connection` inside a `finally` block?
3. Why did `rescheduleAppointment` lock `oldSlotId` and `newSlotId` in ascending order (`Math.min` then `Math.max`)?

---

## Phase 5: Console UI, Authentication & Input Validation

### Classes
- **`PasswordUtil`**: Hashes plain-text passwords with JDK `MessageDigest` (`SHA-256`) into a 64-char hex string.
- **`InputUtil`**: Safely reads integers, ranges, non-empty strings, emails, dates (`YYYY-MM-DD`), and times (`HH:MM`) using `scanner.nextLine()` so invalid input re-prompts instead of crashing.
- **`AuthService`**: Handles `login` (returns `Doctor` with `doctors.id` when a doctor logs in), `registerPatient`, and `addDoctor` (checks duplicate email first).
- **`AdminMenu`**: Console menu for adding/removing doctors, listing doctors, and viewing all appointments.
- **`DoctorMenu`**: Console menu for creating slots, viewing slots/appointments, and calling `bookingService.markCompleted(appointmentId, doctor.getDoctorId())`.
- **`PatientMenu`**: Console menu for searching doctors, viewing available slots, booking, viewing appointments, and calling ownership-checked `rescheduleAppointment(appointmentId, patient.getId(), newSlotId)` and `cancelAppointment(appointmentId, patient.getId())`.
- **`Main`**: Application entry point with Login/Register loop and role-based routing.

### SQL Queries Used
- Reuses Phase 3 DAO queries (`UserDAO.findByEmail`, `UserDAO.emailExists`, `UserDAO.createUser`, `DoctorDAO.findByUserId`, `DoctorDAO.addDoctor`, `DoctorDAO.removeDoctor`, `DoctorDAO.findAllDoctors`, `DoctorDAO.findBySpecialization`, `SlotDAO.findAvailableSlotsByDoctor`, `SlotDAO.findSlotsByDoctor`, `AppointmentDAO.*`).

### Interview Questions
1. Why is `scanner.nextLine()` + `Integer.parseInt()` safer than `scanner.nextInt()` in menu-driven console apps?
2. Why does `AuthService.login` load a `Doctor` via `DoctorDAO.findByUserId(user.getId())` instead of just using `users.id`?
3. Why should passwords be hashed with SHA-256 (or a stronger salted hash in production) before storing in the database?

---

## Phase 6: JUnit 5 Tests for `BookingService`

### Class Added
- **`BookingServiceTest`** (`src/test/java/com/hospital/service/BookingServiceTest.java`): Contains 14 JUnit 5 tests covering booking success, double booking, past slot booking, cancelling/rescheduling completed appointments, reschedule success, reschedule rollback on failure, patient time conflict, slot release on cancel, patient/doctor ownership checks, completing a cancelled appointment, creating a past slot, and missing appointment IDs. Uses `@BeforeEach` to create isolated test users/slots and `@AfterEach` to cascade-delete them without affecting `seed.sql`.

### SQL Queries Used
- Indirectly tests Phase 3 DAO queries through `BookingService`, `UserDAO`, `DoctorDAO`, `SlotDAO`, and `AppointmentDAO` (including `DELETE FROM users WHERE id = ?` cascade cleanup in `@AfterEach`).

### Interview Questions
1. Why do we create fresh test data in `@BeforeEach` and delete it in `@AfterEach` instead of relying on `seed.sql`?
2. How does `testRescheduleToBookedSlotRollsBack` prove that the JDBC transaction rolled back?
3. What is the difference between `assertThrows` in JUnit 5 and a `try-catch` block inside a test method?

---

## Phase 7: Reports, CSV Export & Documentation

### Classes & Files Added/Updated
- **`ReportService`** (`src/main/java/com/hospital/service/ReportService.java`): Uses `AppointmentDAO.findByDate` for daily reports and `AppointmentDAO.findByDateRange(startDate, startDate.plusDays(6))` for 7-day weekly reports. Exports appointments to UTF-8 CSV via `BufferedWriter`, escaping commas, quotes, and newlines safely.
- **`AdminMenu`** & **`Main`**: Added options `5. Daily Appointment Report` and `6. Weekly Appointment Report`, showing status counts (`Booked`, `Completed`, `Cancelled`), prompting for CSV export, and catching `IOException` cleanly.
- **`config.properties.example`**: Template configuration file with placeholder DB credentials.
- **`README.md`**: Complete portfolio documentation with features, setup, run/test commands, seed credentials, Mermaid ER & class diagrams, and business rules.

### SQL Queries Used
- `AppointmentDAO.findByDate`: `BASE_SELECT_SQL + WHERE s.slot_date = ? ORDER BY s.start_time`
- `AppointmentDAO.findByDateRange`: `BASE_SELECT_SQL + WHERE s.slot_date BETWEEN ? AND ? ORDER BY s.slot_date, s.start_time`

### Interview Questions
1. Why must CSV export escape commas and double quotes instead of just joining strings with `,`?
2. Why do we provide `config.properties.example` in Git while keeping real credentials in `config.properties`?
3. How does `Files.newBufferedWriter` inside a `try-with-resources` block prevent resource leaks if an `IOException` happens mid-export?
