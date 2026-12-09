package com.hospital.ui;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.DoctorDAO;
import com.hospital.dao.SlotDAO;
import com.hospital.exception.AppointmentNotFoundException;
import com.hospital.exception.InvalidDateException;
import com.hospital.exception.InvalidOperationException;
import com.hospital.exception.SlotAlreadyBookedException;
import com.hospital.model.Appointment;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.Slot;
import com.hospital.service.BookingService;
import com.hospital.util.InputUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Console menu for Patient users.
 * Enforces ownership on cancel and reschedule by passing patient.getId().
 */
public class PatientMenu {

    private final Scanner scanner;
    private final BookingService bookingService;
    private final DoctorDAO doctorDAO;
    private final SlotDAO slotDAO;
    private final AppointmentDAO appointmentDAO;

    public PatientMenu(Scanner scanner, BookingService bookingService,
                       DoctorDAO doctorDAO, SlotDAO slotDAO, AppointmentDAO appointmentDAO) {
        this.scanner = scanner;
        this.bookingService = bookingService;
        this.doctorDAO = doctorDAO;
        this.slotDAO = slotDAO;
        this.appointmentDAO = appointmentDAO;
    }

    public void show(Patient patient) {
        while (true) {
            System.out.println("\n=== Patient Menu (" + patient.getName() + ") ===");
            System.out.println("1. Search Doctors by Specialization");
            System.out.println("2. View Available Slots for a Doctor");
            System.out.println("3. Book Appointment");
            System.out.println("4. View My Appointments");
            System.out.println("5. Reschedule Appointment");
            System.out.println("6. Cancel Appointment");
            System.out.println("0. Logout");

            int choice = InputUtil.readIntInRange(scanner, "Choose an option: ", 0, 6);

            switch (choice) {
                case 1 -> handleSearchDoctors();
                case 2 -> handleViewAvailableSlots();
                case 3 -> handleBookAppointment(patient);
                case 4 -> handleViewMyAppointments(patient);
                case 5 -> handleReschedule(patient);
                case 6 -> handleCancel(patient);
                case 0 -> {
                    System.out.println("Logged out.");
                    return;
                }
            }
        }
    }

    private void handleSearchDoctors() {
        String keyword = InputUtil.readNonEmptyString(scanner, "Enter specialization (e.g. Cardiology): ");
        try {
            List<Doctor> doctors = doctorDAO.findBySpecialization(keyword);
            if (doctors.isEmpty()) {
                System.out.println("No doctors found matching '" + keyword + "'.");
                return;
            }
            System.out.println("\n--- Matching Doctors ---");
            for (Doctor d : doctors) {
                System.out.printf("Doctor ID: %d | %s | Specialization: %s%n",
                        d.getDoctorId(), d.getName(), d.getSpecialization());
            }
        } catch (SQLException e) {
            System.out.println("Database error while searching doctors: " + e.getMessage());
        }
    }

    private void handleViewAvailableSlots() {
        showAllDoctorsHelper();
        int doctorId = InputUtil.readInt(scanner, "Enter Doctor ID to view available slots: ");
        showAvailableSlotsForDoctor(doctorId);
    }

    private void handleBookAppointment(Patient patient) {
        System.out.println("\n--- Book Appointment ---");
        showAllDoctorsHelper();
        int doctorId = InputUtil.readInt(scanner, "Enter Doctor ID: ");
        if (!showAvailableSlotsForDoctor(doctorId)) {
            return;
        }

        int slotId = InputUtil.readInt(scanner, "Enter Slot ID to book (0 to cancel): ");
        if (slotId == 0) {
            return;
        }

        try {
            Appointment booked = bookingService.bookAppointment(patient.getId(), slotId);
            System.out.println("Appointment booked successfully! Appointment ID: " + booked.getId()
                    + " | Date: " + booked.getSlotDate()
                    + " " + booked.getStartTime() + "-" + booked.getEndTime());
        } catch (SlotAlreadyBookedException | InvalidDateException | InvalidOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while booking appointment: " + e.getMessage());
        }
    }

    private void handleViewMyAppointments(Patient patient) {
        System.out.println("\n--- My Appointments ---");
        try {
            List<Appointment> appointments = appointmentDAO.findByPatientId(patient.getId());
            if (appointments.isEmpty()) {
                System.out.println("You have no appointments.");
                return;
            }
            for (Appointment a : appointments) {
                System.out.printf("Appt ID: %d | Date: %s %s-%s | Doctor: %s (%s) | Status: %s%n",
                        a.getId(), a.getSlotDate(), a.getStartTime(), a.getEndTime(),
                        a.getDoctorName(), a.getSpecialization(), a.getStatus());
            }
        } catch (SQLException e) {
            System.out.println("Database error while loading appointments: " + e.getMessage());
        }
    }

    private void handleReschedule(Patient patient) {
        System.out.println("\n--- Reschedule Appointment ---");
        handleViewMyAppointments(patient);

        int appointmentId = InputUtil.readInt(scanner, "Enter Appointment ID to reschedule (0 to cancel): ");
        if (appointmentId == 0) {
            return;
        }

        showAllDoctorsHelper();
        int doctorId = InputUtil.readInt(scanner, "Enter Doctor ID for the new slot: ");
        if (!showAvailableSlotsForDoctor(doctorId)) {
            return;
        }

        int newSlotId = InputUtil.readInt(scanner, "Enter new Slot ID (0 to cancel): ");
        if (newSlotId == 0) {
            return;
        }

        try {
            Appointment updated = bookingService.rescheduleAppointment(appointmentId, patient.getId(), newSlotId);
            System.out.println("Appointment rescheduled! New slot: "
                    + updated.getSlotDate() + " " + updated.getStartTime() + "-" + updated.getEndTime()
                    + " with " + updated.getDoctorName());
        } catch (AppointmentNotFoundException | SlotAlreadyBookedException
                 | InvalidDateException | InvalidOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while rescheduling: " + e.getMessage());
        }
    }

    private void handleCancel(Patient patient) {
        System.out.println("\n--- Cancel Appointment ---");
        handleViewMyAppointments(patient);

        int appointmentId = InputUtil.readInt(scanner, "Enter Appointment ID to cancel (0 to go back): ");
        if (appointmentId == 0) {
            return;
        }

        try {
            bookingService.cancelAppointment(appointmentId, patient.getId());
            System.out.println("Appointment " + appointmentId + " cancelled successfully.");
        } catch (AppointmentNotFoundException | InvalidOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while cancelling: " + e.getMessage());
        }
    }

    private void showAllDoctorsHelper() {
        try {
            List<Doctor> doctors = doctorDAO.findAllDoctors();
            System.out.println("\n--- Doctors ---");
            for (Doctor d : doctors) {
                System.out.printf("Doctor ID: %d | %s | %s%n",
                        d.getDoctorId(), d.getName(), d.getSpecialization());
            }
        } catch (SQLException e) {
            System.out.println("Database error while loading doctors: " + e.getMessage());
        }
    }

    private boolean showAvailableSlotsForDoctor(int doctorId) {
        try {
            List<Slot> slots = slotDAO.findAvailableSlotsByDoctor(doctorId);
            if (slots.isEmpty()) {
                System.out.println("No available upcoming slots for Doctor ID " + doctorId + ".");
                return false;
            }
            System.out.println("\n--- Available Slots ---");
            for (Slot s : slots) {
                System.out.printf("Slot ID: %d | Date: %s | Time: %s - %s%n",
                        s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime());
            }
            return true;
        } catch (SQLException e) {
            System.out.println("Database error while loading slots: " + e.getMessage());
            return false;
        }
    }
}
