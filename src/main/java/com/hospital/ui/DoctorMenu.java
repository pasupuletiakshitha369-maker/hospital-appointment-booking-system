package com.hospital.ui;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.SlotDAO;
import com.hospital.exception.AppointmentNotFoundException;
import com.hospital.exception.InvalidDateException;
import com.hospital.exception.InvalidOperationException;
import com.hospital.model.Appointment;
import com.hospital.model.Doctor;
import com.hospital.model.Slot;
import com.hospital.service.BookingService;
import com.hospital.util.InputUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Scanner;

/**
 * Console menu for Doctor users.
 * Always passes doctor.getDoctorId() (doctors.id) to slot and appointment methods.
 */
public class DoctorMenu {

    private final Scanner scanner;
    private final BookingService bookingService;
    private final SlotDAO slotDAO;
    private final AppointmentDAO appointmentDAO;

    public DoctorMenu(Scanner scanner, BookingService bookingService,
                      SlotDAO slotDAO, AppointmentDAO appointmentDAO) {
        this.scanner = scanner;
        this.bookingService = bookingService;
        this.slotDAO = slotDAO;
        this.appointmentDAO = appointmentDAO;
    }

    public void show(Doctor doctor) {
        while (true) {
            System.out.println("\n=== Doctor Menu (" + doctor.getName()
                    + " - " + doctor.getSpecialization() + ") ===");
            System.out.println("1. Add Available Time Slot");
            System.out.println("2. View My Slots");
            System.out.println("3. View My Appointments");
            System.out.println("4. Mark Appointment as Completed");
            System.out.println("0. Logout");

            int choice = InputUtil.readIntInRange(scanner, "Choose an option: ", 0, 4);

            switch (choice) {
                case 1 -> handleAddSlot(doctor);
                case 2 -> handleViewMySlots(doctor);
                case 3 -> handleViewMyAppointments(doctor);
                case 4 -> handleMarkCompleted(doctor);
                case 0 -> {
                    System.out.println("Logged out.");
                    return;
                }
            }
        }
    }

    private void handleAddSlot(Doctor doctor) {
        System.out.println("\n--- Add Time Slot ---");
        LocalDate date = InputUtil.readDate(scanner, "Date (YYYY-MM-DD): ");
        LocalTime startTime = InputUtil.readTime(scanner, "Start time (HH:MM): ");
        LocalTime endTime = InputUtil.readTime(scanner, "End time (HH:MM): ");

        try {
            int slotId = bookingService.addSlot(doctor.getDoctorId(), date, startTime, endTime);
            System.out.println("Slot created successfully! Slot ID: " + slotId);
        } catch (InvalidDateException | InvalidOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while adding slot: " + e.getMessage());
        }
    }

    private void handleViewMySlots(Doctor doctor) {
        System.out.println("\n--- My Time Slots ---");
        try {
            List<Slot> slots = slotDAO.findSlotsByDoctor(doctor.getDoctorId());
            if (slots.isEmpty()) {
                System.out.println("You have not created any slots yet.");
                return;
            }
            for (Slot s : slots) {
                System.out.printf("Slot ID: %d | Date: %s | Time: %s - %s | Status: %s%n",
                        s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime(),
                        s.isBooked() ? "BOOKED" : "AVAILABLE");
            }
        } catch (SQLException e) {
            System.out.println("Database error while loading slots: " + e.getMessage());
        }
    }

    private void handleViewMyAppointments(Doctor doctor) {
        System.out.println("\n--- My Appointments ---");
        try {
            List<Appointment> appointments = appointmentDAO.findByDoctorId(doctor.getDoctorId());
            if (appointments.isEmpty()) {
                System.out.println("No appointments found.");
                return;
            }
            for (Appointment a : appointments) {
                System.out.printf("Appt ID: %d | Date: %s %s-%s | Patient: %s | Status: %s%n",
                        a.getId(), a.getSlotDate(), a.getStartTime(), a.getEndTime(),
                        a.getPatientName(), a.getStatus());
            }
        } catch (SQLException e) {
            System.out.println("Database error while loading appointments: " + e.getMessage());
        }
    }

    private void handleMarkCompleted(Doctor doctor) {
        System.out.println("\n--- Mark Appointment Completed ---");
        handleViewMyAppointments(doctor);
        int appointmentId = InputUtil.readInt(scanner, "Enter Appointment ID to mark completed (0 to cancel): ");
        if (appointmentId == 0) {
            return;
        }

        try {
            // Pass doctors.id so a doctor can only complete their own appointments
            bookingService.markCompleted(appointmentId, doctor.getDoctorId());
            System.out.println("Appointment " + appointmentId + " marked as COMPLETED.");
        } catch (AppointmentNotFoundException | InvalidOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while updating appointment: " + e.getMessage());
        }
    }
}
