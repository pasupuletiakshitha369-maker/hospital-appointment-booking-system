package com.hospital.ui;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.DoctorDAO;
import com.hospital.dao.SlotDAO;
import com.hospital.exception.InvalidOperationException;
import com.hospital.model.Admin;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.User;
import com.hospital.service.AuthService;
import com.hospital.service.BookingService;
import com.hospital.service.ReportService;
import com.hospital.util.InputUtil;

import java.sql.SQLException;
import java.util.Scanner;

/**
 * Main entry point for the console-based Hospital Appointment Booking System.
 */
public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        AuthService authService = new AuthService();
        BookingService bookingService = new BookingService();
        DoctorDAO doctorDAO = new DoctorDAO();
        SlotDAO slotDAO = new SlotDAO();
        AppointmentDAO appointmentDAO = new AppointmentDAO();
        ReportService reportService = new ReportService(appointmentDAO);

        AdminMenu adminMenu = new AdminMenu(scanner, authService, doctorDAO, appointmentDAO, reportService);
        DoctorMenu doctorMenu = new DoctorMenu(scanner, bookingService, slotDAO, appointmentDAO);
        PatientMenu patientMenu = new PatientMenu(scanner, bookingService, doctorDAO, slotDAO, appointmentDAO);

        System.out.println("===========================================");
        System.out.println("  Hospital Appointment Booking System");
        System.out.println("===========================================");

        while (true) {
            System.out.println("\n=== Main Menu ===");
            System.out.println("1. Login");
            System.out.println("2. Register as Patient");
            System.out.println("0. Exit");

            int choice = InputUtil.readIntInRange(scanner, "Choose an option: ", 0, 2);

            switch (choice) {
                case 1 -> handleLogin(scanner, authService, adminMenu, doctorMenu, patientMenu);
                case 2 -> handleRegister(scanner, authService);
                case 0 -> {
                    System.out.println("Goodbye!");
                    scanner.close();
                    return;
                }
            }
        }
    }

    private static void handleLogin(Scanner scanner, AuthService authService,
                                    AdminMenu adminMenu, DoctorMenu doctorMenu, PatientMenu patientMenu) {
        System.out.println("\n--- Login ---");
        String email = InputUtil.readEmail(scanner, "Email: ");
        String password = InputUtil.readNonEmptyString(scanner, "Password: ");

        try {
            User user = authService.login(email, password);
            System.out.println("Welcome, " + user.getName() + " (" + user.getRole() + ")!");

            if (user instanceof Admin admin) {
                adminMenu.show(admin);
            } else if (user instanceof Doctor doctor) {
                doctorMenu.show(doctor);
            } else if (user instanceof Patient patient) {
                patientMenu.show(patient);
            }
        } catch (InvalidOperationException e) {
            System.out.println("Login failed: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error during login: " + e.getMessage());
        }
    }

    private static void handleRegister(Scanner scanner, AuthService authService) {
        System.out.println("\n--- Patient Registration ---");
        String name = InputUtil.readNonEmptyString(scanner, "Full name: ");
        String email = InputUtil.readEmail(scanner, "Email: ");
        String password = InputUtil.readNonEmptyString(scanner, "Password: ");

        try {
            Patient patient = authService.registerPatient(name, email, password);
            System.out.println("Registration successful! Your Patient ID is "
                    + patient.getId() + ". You can now login.");
        } catch (InvalidOperationException e) {
            System.out.println("Registration failed: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error during registration: " + e.getMessage());
        }
    }
}
