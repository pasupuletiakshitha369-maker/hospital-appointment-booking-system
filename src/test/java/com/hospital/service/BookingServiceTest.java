package com.hospital.service;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.DoctorDAO;
import com.hospital.dao.SlotDAO;
import com.hospital.dao.UserDAO;
import com.hospital.exception.AppointmentNotFoundException;
import com.hospital.exception.InvalidDateException;
import com.hospital.exception.InvalidOperationException;
import com.hospital.exception.SlotAlreadyBookedException;
import com.hospital.model.Appointment;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.Slot;
import com.hospital.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration-style JUnit 5 tests for BookingService business rules and transactions.
 * Creates isolated test users and slots in @BeforeEach and deletes them in @AfterEach
 * so seed data is never modified or depended upon.
 */
class BookingServiceTest {

    private UserDAO userDAO;
    private DoctorDAO doctorDAO;
    private SlotDAO slotDAO;
    private AppointmentDAO appointmentDAO;
    private BookingService bookingService;

    private Patient patient1;
    private Patient patient2;
    private Doctor doctor1;
    private Doctor doctor2;

    private Slot futureSlot1;
    private Slot futureSlot2;
    private Slot sameTimeDoctor2Slot;
    private Slot pastSlot;

    @BeforeEach
    void setUp() throws SQLException {
        userDAO = new UserDAO();
        doctorDAO = new DoctorDAO();
        slotDAO = new SlotDAO();
        appointmentDAO = new AppointmentDAO();
        bookingService = new BookingService(slotDAO, appointmentDAO);

        // Unique suffix prevents email collisions with seed data or parallel runs
        String tag = String.valueOf(System.nanoTime());
        String hash = PasswordUtil.hashPassword("test123");

        patient1 = new Patient("Test Patient 1", "p1." + tag + "@test.com", hash);
        userDAO.createUser(patient1);

        patient2 = new Patient("Test Patient 2", "p2." + tag + "@test.com", hash);
        userDAO.createUser(patient2);

        doctor1 = new Doctor("Test Doctor 1", "d1." + tag + "@test.com", hash, "Cardiology");
        doctorDAO.addDoctor(doctor1);

        doctor2 = new Doctor("Test Doctor 2", "d2." + tag + "@test.com", hash, "Dermatology");
        doctorDAO.addDoctor(doctor2);

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate yesterday = LocalDate.now().minusDays(1);

        futureSlot1 = new Slot(doctor1.getDoctorId(), tomorrow,
                LocalTime.of(9, 0), LocalTime.of(9, 30), false);
        slotDAO.addSlot(futureSlot1);

        futureSlot2 = new Slot(doctor1.getDoctorId(), tomorrow,
                LocalTime.of(10, 0), LocalTime.of(10, 30), false);
        slotDAO.addSlot(futureSlot2);

        // Same date and time as futureSlot1, but with doctor2 (for time conflict test)
        sameTimeDoctor2Slot = new Slot(doctor2.getDoctorId(), tomorrow,
                LocalTime.of(9, 0), LocalTime.of(9, 30), false);
        slotDAO.addSlot(sameTimeDoctor2Slot);

        pastSlot = new Slot(doctor1.getDoctorId(), yesterday,
                LocalTime.of(10, 0), LocalTime.of(10, 30), false);
        slotDAO.addSlot(pastSlot);
    }

    @AfterEach
    void tearDown() throws SQLException {
        // Deleting test users cascades to doctors, slots, and appointments created during the test
        deleteUserIfExists(patient1 != null ? patient1.getId() : 0);
        deleteUserIfExists(patient2 != null ? patient2.getId() : 0);
        deleteUserIfExists(doctor1 != null ? doctor1.getId() : 0);
        deleteUserIfExists(doctor2 != null ? doctor2.getId() : 0);
    }

    private void deleteUserIfExists(int userId) throws SQLException {
        if (userId > 0) {
            userDAO.deleteUser(userId);
        }
    }

    @Test
    @DisplayName("1. Booking an available future slot succeeds and marks slot booked")
    void testBookAppointmentSuccess() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        assertNotNull(appt);
        assertTrue(appt.getId() > 0);
        assertEquals("BOOKED", appt.getStatus());
        assertTrue(slotDAO.findById(futureSlot1.getId()).isBooked());
    }

    @Test
    @DisplayName("2. Double booking the same slot throws SlotAlreadyBookedException")
    void testDoubleBookingThrowsException() throws Exception {
        bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        assertThrows(SlotAlreadyBookedException.class,
                () -> bookingService.bookAppointment(patient2.getId(), futureSlot1.getId()));
    }

    @Test
    @DisplayName("3. Booking a slot in the past throws InvalidDateException")
    void testBookPastSlotThrowsException() {
        assertThrows(InvalidDateException.class,
                () -> bookingService.bookAppointment(patient1.getId(), pastSlot.getId()));
    }

    @Test
    @DisplayName("4. Cancelling a completed appointment throws InvalidOperationException")
    void testCancelCompletedAppointmentThrowsException() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());
        bookingService.markCompleted(appt.getId(), doctor1.getDoctorId());

        assertThrows(InvalidOperationException.class,
                () -> bookingService.cancelAppointment(appt.getId(), patient1.getId()));
    }

    @Test
    @DisplayName("5. Rescheduling a completed appointment throws InvalidOperationException")
    void testRescheduleCompletedAppointmentThrowsException() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());
        bookingService.markCompleted(appt.getId(), doctor1.getDoctorId());

        assertThrows(InvalidOperationException.class,
                () -> bookingService.rescheduleAppointment(
                        appt.getId(), patient1.getId(), futureSlot2.getId()));
    }

    @Test
    @DisplayName("6. Rescheduling to an available slot frees old slot and books new slot")
    void testRescheduleAppointmentSuccess() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        Appointment updated = bookingService.rescheduleAppointment(
                appt.getId(), patient1.getId(), futureSlot2.getId());

        assertEquals(futureSlot2.getId(), updated.getSlotId());
        assertFalse(slotDAO.findById(futureSlot1.getId()).isBooked());
        assertTrue(slotDAO.findById(futureSlot2.getId()).isBooked());
    }

    @Test
    @DisplayName("7. Rescheduling to an already-booked slot rolls back so old slot stays booked")
    void testRescheduleToBookedSlotRollsBack() throws Exception {
        Appointment appt1 = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());
        bookingService.bookAppointment(patient2.getId(), futureSlot2.getId());

        assertThrows(SlotAlreadyBookedException.class,
                () -> bookingService.rescheduleAppointment(
                        appt1.getId(), patient1.getId(), futureSlot2.getId()));

        // Verify rollback: old slot remains booked and appointment still points to old slot
        assertTrue(slotDAO.findById(futureSlot1.getId()).isBooked());
        assertEquals(futureSlot1.getId(), appointmentDAO.findById(appt1.getId()).getSlotId());
    }

    @Test
    @DisplayName("8. Booking two overlapping appointments for the same patient throws InvalidOperationException")
    void testPatientTimeConflictThrowsException() throws Exception {
        bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        assertThrows(InvalidOperationException.class,
                () -> bookingService.bookAppointment(patient1.getId(), sameTimeDoctor2Slot.getId()));
    }

    @Test
    @DisplayName("9. Cancelling a booked appointment frees the slot for re-booking")
    void testCancelFreesSlot() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        bookingService.cancelAppointment(appt.getId(), patient1.getId());

        assertEquals("CANCELLED", appointmentDAO.findById(appt.getId()).getStatus());
        assertFalse(slotDAO.findById(futureSlot1.getId()).isBooked());

        // Another patient can now book the freed slot
        Appointment rebooked = bookingService.bookAppointment(patient2.getId(), futureSlot1.getId());
        assertEquals("BOOKED", rebooked.getStatus());
    }

    @Test
    @DisplayName("10. Cancelling an appointment by another patient throws InvalidOperationException")
    void testCancelByWrongPatientThrowsException() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        assertThrows(InvalidOperationException.class,
                () -> bookingService.cancelAppointment(appt.getId(), patient2.getId()));
    }

    @Test
    @DisplayName("11. Marking an appointment completed by another doctor throws InvalidOperationException")
    void testMarkCompletedByWrongDoctorThrowsException() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());

        assertThrows(InvalidOperationException.class,
                () -> bookingService.markCompleted(appt.getId(), doctor2.getDoctorId()));
    }

    @Test
    @DisplayName("12. Marking a cancelled appointment completed throws InvalidOperationException")
    void testMarkCompletedOnCancelledAppointmentThrowsException() throws Exception {
        Appointment appt = bookingService.bookAppointment(patient1.getId(), futureSlot1.getId());
        bookingService.cancelAppointment(appt.getId(), patient1.getId());

        assertThrows(InvalidOperationException.class,
                () -> bookingService.markCompleted(appt.getId(), doctor1.getDoctorId()));
    }

    @Test
    @DisplayName("13. Creating a slot in the past throws InvalidDateException")
    void testAddSlotWithPastDateThrowsException() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        assertThrows(InvalidDateException.class,
                () -> bookingService.addSlot(
                        doctor1.getDoctorId(), yesterday,
                        LocalTime.of(10, 0), LocalTime.of(10, 30)));
    }

    @Test
    @DisplayName("14. Cancelling a non-existent appointment throws AppointmentNotFoundException")
    void testCancelNonExistentAppointmentThrowsException() {
        assertThrows(AppointmentNotFoundException.class,
                () -> bookingService.cancelAppointment(9999999));
    }
}
