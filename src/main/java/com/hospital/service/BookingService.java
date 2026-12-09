package com.hospital.service;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.SlotDAO;
import com.hospital.exception.AppointmentNotFoundException;
import com.hospital.exception.InvalidDateException;
import com.hospital.exception.InvalidOperationException;
import com.hospital.exception.SlotAlreadyBookedException;
import com.hospital.model.Appointment;
import com.hospital.model.Slot;
import com.hospital.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Service layer holding all business rules and JDBC transaction handling
 * for slots and appointments.
 */
public class BookingService {

    private final SlotDAO slotDAO;
    private final AppointmentDAO appointmentDAO;

    public BookingService() {
        this(new SlotDAO(), new AppointmentDAO());
    }

    public BookingService(SlotDAO slotDAO, AppointmentDAO appointmentDAO) {
        this.slotDAO = slotDAO;
        this.appointmentDAO = appointmentDAO;
    }

    /**
     * Opens a JDBC connection. Kept as a protected method so tests can override if needed.
     */
    protected Connection getConnection() throws SQLException {
        return DBConnection.getConnection();
    }

    /**
     * Creates a new available time slot for a doctor after validating date and time rules.
     */
    public int addSlot(int doctorId, LocalDate slotDate, LocalTime startTime, LocalTime endTime)
            throws InvalidDateException, InvalidOperationException, SQLException {
        if (slotDate == null || startTime == null || endTime == null) {
            throw new InvalidDateException("Date, start time, and end time are required.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new InvalidDateException("End time must be after start time.");
        }
        if (isDateTimeInPast(slotDate, startTime)) {
            throw new InvalidDateException("Cannot create a slot in the past.");
        }
        if (slotDAO.existsDuplicateSlot(doctorId, slotDate, startTime, endTime)) {
            throw new InvalidOperationException("A slot already exists for this doctor at the same date and time.");
        }

        Slot slot = new Slot(doctorId, slotDate, startTime, endTime, false);
        return slotDAO.addSlot(slot);
    }

    /**
     * Books an available future slot for a patient inside one atomic JDBC transaction.
     */
    public Appointment bookAppointment(int patientId, int slotId)
            throws SlotAlreadyBookedException, InvalidDateException, InvalidOperationException, SQLException {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            // Lock the slot row so two patients cannot book it at the same time
            Slot slot = slotDAO.findByIdForUpdate(conn, slotId);
            if (slot == null) {
                throw new InvalidOperationException("Slot with ID " + slotId + " does not exist.");
            }
            if (isDateTimeInPast(slot.getSlotDate(), slot.getStartTime())) {
                throw new InvalidDateException("Cannot book a slot in the past.");
            }
            if (slot.isBooked()) {
                throw new SlotAlreadyBookedException("Slot ID " + slotId + " is already booked.");
            }
            if (appointmentDAO.hasPatientAppointmentAtTime(
                    conn, patientId, slot.getSlotDate(), slot.getStartTime(), slot.getEndTime())) {
                throw new InvalidOperationException(
                        "You already have a booked appointment at this date and time.");
            }

            // Mark slot as booked and insert the appointment in the same transaction
            slotDAO.updateSlotBookedStatus(conn, slotId, true);
            Appointment appointment = new Appointment(patientId, slotId, "BOOKED");
            int appointmentId = appointmentDAO.createAppointment(conn, appointment);

            Appointment saved = appointmentDAO.findById(conn, appointmentId);
            conn.commit();
            return saved != null ? saved : appointment;
        } catch (Exception e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            restoreAndClose(conn);
        }
    }

    /**
     * Cancels an appointment without checking patient ownership.
     */
    public void cancelAppointment(int appointmentId)
            throws AppointmentNotFoundException, InvalidOperationException, SQLException {
        cancelAppointmentInternal(appointmentId, null);
    }

    /**
     * Cancels an appointment after verifying it belongs to the given patient.
     */
    public void cancelAppointment(int appointmentId, int patientId)
            throws AppointmentNotFoundException, InvalidOperationException, SQLException {
        cancelAppointmentInternal(appointmentId, patientId);
    }

    private void cancelAppointmentInternal(int appointmentId, Integer expectedPatientId)
            throws AppointmentNotFoundException, InvalidOperationException, SQLException {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            Appointment appointment = appointmentDAO.findById(conn, appointmentId);
            if (appointment == null) {
                throw new AppointmentNotFoundException("Appointment with ID " + appointmentId + " not found.");
            }
            if (expectedPatientId != null && appointment.getPatientId() != expectedPatientId) {
                throw new InvalidOperationException("You can only cancel your own appointments.");
            }
            if ("COMPLETED".equalsIgnoreCase(appointment.getStatus())) {
                throw new InvalidOperationException("Cannot cancel a completed appointment.");
            }
            if ("CANCELLED".equalsIgnoreCase(appointment.getStatus())) {
                throw new InvalidOperationException("Appointment is already cancelled.");
            }

            // Lock the slot, free it, and mark the appointment CANCELLED together
            slotDAO.findByIdForUpdate(conn, appointment.getSlotId());
            appointmentDAO.updateStatus(conn, appointmentId, "CANCELLED");
            slotDAO.updateSlotBookedStatus(conn, appointment.getSlotId(), false);

            conn.commit();
        } catch (Exception e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            restoreAndClose(conn);
        }
    }

    /**
     * Reschedules an appointment to a new slot without checking patient ownership.
     */
    public Appointment rescheduleAppointment(int appointmentId, int newSlotId)
            throws AppointmentNotFoundException, SlotAlreadyBookedException,
            InvalidDateException, InvalidOperationException, SQLException {
        return rescheduleInternal(appointmentId, null, newSlotId);
    }

    /**
     * Reschedules an appointment to a new slot after verifying patient ownership.
     */
    public Appointment rescheduleAppointment(int appointmentId, int patientId, int newSlotId)
            throws AppointmentNotFoundException, SlotAlreadyBookedException,
            InvalidDateException, InvalidOperationException, SQLException {
        return rescheduleInternal(appointmentId, patientId, newSlotId);
    }

    private Appointment rescheduleInternal(int appointmentId, Integer expectedPatientId, int newSlotId)
            throws AppointmentNotFoundException, SlotAlreadyBookedException,
            InvalidDateException, InvalidOperationException, SQLException {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            Appointment appointment = appointmentDAO.findById(conn, appointmentId);
            if (appointment == null) {
                throw new AppointmentNotFoundException("Appointment with ID " + appointmentId + " not found.");
            }
            if (expectedPatientId != null && appointment.getPatientId() != expectedPatientId) {
                throw new InvalidOperationException("You can only reschedule your own appointments.");
            }
            if ("COMPLETED".equalsIgnoreCase(appointment.getStatus())) {
                throw new InvalidOperationException("Cannot reschedule a completed appointment.");
            }
            if ("CANCELLED".equalsIgnoreCase(appointment.getStatus())) {
                throw new InvalidOperationException("Cannot reschedule a cancelled appointment.");
            }

            int oldSlotId = appointment.getSlotId();
            if (oldSlotId == newSlotId) {
                throw new InvalidOperationException("New slot must be different from the current slot.");
            }

            // Lock both slots in ascending ID order to avoid deadlocks
            int firstLockId = Math.min(oldSlotId, newSlotId);
            int secondLockId = Math.max(oldSlotId, newSlotId);
            Slot firstSlot = slotDAO.findByIdForUpdate(conn, firstLockId);
            Slot secondSlot = slotDAO.findByIdForUpdate(conn, secondLockId);

            Slot newSlot = (newSlotId == firstLockId) ? firstSlot : secondSlot;
            if (newSlot == null) {
                throw new InvalidOperationException("Target slot with ID " + newSlotId + " does not exist.");
            }
            if (isDateTimeInPast(newSlot.getSlotDate(), newSlot.getStartTime())) {
                throw new InvalidDateException("Cannot reschedule to a slot in the past.");
            }
            if (newSlot.isBooked()) {
                throw new SlotAlreadyBookedException("Slot ID " + newSlotId + " is already booked.");
            }
            if (appointmentDAO.hasPatientAppointmentAtTime(
                    conn, appointment.getPatientId(),
                    newSlot.getSlotDate(), newSlot.getStartTime(), newSlot.getEndTime(),
                    appointmentId)) {
                throw new InvalidOperationException(
                        "You already have another booked appointment at this date and time.");
            }

            // Atomically release old slot, book new slot, and update the appointment's slot_id
            slotDAO.updateSlotBookedStatus(conn, oldSlotId, false);
            slotDAO.updateSlotBookedStatus(conn, newSlotId, true);
            appointmentDAO.updateSlot(conn, appointmentId, newSlotId);

            Appointment updated = appointmentDAO.findById(conn, appointmentId);
            conn.commit();
            return updated;
        } catch (Exception e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            restoreAndClose(conn);
        }
    }

    /**
     * Marks an appointment as COMPLETED without checking doctor ownership.
     */
    public void markCompleted(int appointmentId)
            throws AppointmentNotFoundException, InvalidOperationException, SQLException {
        markCompletedInternal(appointmentId, null);
    }

    /**
     * Marks an appointment as COMPLETED after verifying the slot belongs to the given doctor.
     */
    public void markCompleted(int appointmentId, int doctorId)
            throws AppointmentNotFoundException, InvalidOperationException, SQLException {
        markCompletedInternal(appointmentId, doctorId);
    }

    private void markCompletedInternal(int appointmentId, Integer expectedDoctorId)
            throws AppointmentNotFoundException, InvalidOperationException, SQLException {
        try (Connection conn = getConnection()) {
            Appointment appointment = appointmentDAO.findById(conn, appointmentId);
            if (appointment == null) {
                throw new AppointmentNotFoundException("Appointment with ID " + appointmentId + " not found.");
            }
            if (expectedDoctorId != null) {
                Slot slot = slotDAO.findById(conn, appointment.getSlotId());
                if (slot == null || slot.getDoctorId() != expectedDoctorId) {
                    throw new InvalidOperationException("You can only complete your own appointments.");
                }
            }
            if ("CANCELLED".equalsIgnoreCase(appointment.getStatus())) {
                throw new InvalidOperationException("Cannot mark a cancelled appointment as completed.");
            }
            if ("COMPLETED".equalsIgnoreCase(appointment.getStatus())) {
                throw new InvalidOperationException("Appointment is already marked as completed.");
            }

            appointmentDAO.updateStatus(conn, appointmentId, "COMPLETED");
        }
    }

    private boolean isDateTimeInPast(LocalDate date, LocalTime startTime) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            return true;
        }
        return date.isEqual(today) && !startTime.isAfter(LocalTime.now());
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Keep original exception as the primary error
            }
        }
    }

    private void restoreAndClose(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
                // Ignore cleanup error on close
            }
            try {
                conn.close();
            } catch (SQLException ignored) {
                // Ignore close error
            }
        }
    }
}
