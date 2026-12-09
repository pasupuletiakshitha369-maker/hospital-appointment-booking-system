package com.hospital.ui;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.DoctorDAO;
import com.hospital.exception.InvalidOperationException;
import com.hospital.model.Admin;
import com.hospital.model.Appointment;
import com.hospital.model.Doctor;
import com.hospital.service.AuthService;
import com.hospital.util.InputUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Console menu for Admin users.
 */
public class AdminMenu {

    private final Scanner scanner;
    private final AuthService authService;
    private final DoctorDAO doctorDAO;
    private final AppointmentDAO appointmentDAO;

    public AdminMenu(Scanner scanner, AuthService authService,
                     DoctorDAO doctorDAO, AppointmentDAO appointmentDAO) {
        this.scanner = scanner;
        this.authService = authService;
        this.doctorDAO = doctorDAO;
        this.appointmentDAO = appointmentDAO;
    }

    public void show(Admin admin) {
        while (true) {
            System.out.println("\n=== Admin Menu (" + admin.getName() + ") ===");
            System.out.println("1. Add Doctor");
            System.out.println("2. Remove Doctor");
            System.out.println("3. View All Doctors");
            System.out.println("4. View All Appointments");
            System.out.println("0. Logout");

            int choice = InputUtil.readIntInRange(scanner, "Choose an option: ", 0, 4);

            switch (choice) {
                case 1 -> handleAddDoctor();
                case 2 -> handleRemoveDoctor();
                case 3 -> handleViewAllDoctors();
                case 4 -> handleViewAllAppointments();
                case 0 -> {
                    System.out.println("Logged out.");
                    return;
                }
            }
        }
    }

    private void handleAddDoctor() {
        System.out.println("\n--- Add New Doctor ---");
        String name = InputUtil.readNonEmptyString(scanner, "Doctor name: ");
        String email = InputUtil.readEmail(scanner, "Doctor email: ");
        String password = InputUtil.readNonEmptyString(scanner, "Temporary password: ");
        String specialization = InputUtil.readNonEmptyString(scanner, "Specialization: ");

        try {
            Doctor created = authService.addDoctor(name, email, password, specialization);
            System.out.println("Doctor added successfully! Doctor ID: " + created.getDoctorId());
        } catch (InvalidOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while adding doctor: " + e.getMessage());
        }
    }

    private void handleRemoveDoctor() {
        System.out.println("\n--- Remove Doctor ---");
        handleViewAllDoctors();
        int doctorId = InputUtil.readInt(scanner, "Enter Doctor ID to remove (0 to cancel): ");
        if (doctorId == 0) {
            return;
        }

        try {
            boolean removed = doctorDAO.removeDoctor(doctorId);
            if (removed) {
                System.out.println("Doctor removed successfully.");
            } else {
                System.out.println("No doctor found with ID " + doctorId + ".");
            }
        } catch (SQLException e) {
            System.out.println("Database error while removing doctor: " + e.getMessage());
        }
    }

    private void handleViewAllDoctors() {
        System.out.println("\n--- All Doctors ---");
        try {
            List<Doctor> doctors = doctorDAO.findAllDoctors();
            if (doctors.isEmpty()) {
                System.out.println("No doctors registered.");
                return;
            }
            for (Doctor d : doctors) {
                System.out.printf("ID: %d | Name: %s | Specialization: %s | Email: %s%n",
                        d.getDoctorId(), d.getName(), d.getSpecialization(), d.getEmail());
            }
        } catch (SQLException e) {
            System.out.println("Database error while loading doctors: " + e.getMessage());
        }
    }

    private void handleViewAllAppointments() {
        System.out.println("\n--- All Appointments ---");
        try {
            List<Appointment> appointments = appointmentDAO.findAll();
            if (appointments.isEmpty()) {
                System.out.println("No appointments found.");
                return;
            }
            for (Appointment a : appointments) {
                System.out.printf("Appt ID: %d | Date: %s %s-%s | Patient: %s | Doctor: %s (%s) | Status: %s%n",
                        a.getId(), a.getSlotDate(), a.getStartTime(), a.getEndTime(),
                        a.getPatientName(), a.getDoctorName(), a.getSpecialization(), a.getStatus());
            }
        } catch (SQLException e) {
            System.out.println("Database error while loading appointments: " + e.getMessage());
        }
    }
}
