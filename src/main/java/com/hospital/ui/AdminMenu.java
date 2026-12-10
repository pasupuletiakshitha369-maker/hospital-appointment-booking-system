package com.hospital.ui;

import com.hospital.dao.AppointmentDAO;
import com.hospital.dao.DoctorDAO;
import com.hospital.exception.InvalidOperationException;
import com.hospital.model.Admin;
import com.hospital.model.Appointment;
import com.hospital.model.Doctor;
import com.hospital.service.AuthService;
import com.hospital.service.ReportService;
import com.hospital.util.InputUtil;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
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
    private final ReportService reportService;

    public AdminMenu(Scanner scanner, AuthService authService,
                     DoctorDAO doctorDAO, AppointmentDAO appointmentDAO, ReportService reportService) {
        this.scanner = scanner;
        this.authService = authService;
        this.doctorDAO = doctorDAO;
        this.appointmentDAO = appointmentDAO;
        this.reportService = reportService;
    }

    public void show(Admin admin) {
        while (true) {
            System.out.println("\n=== Admin Menu (" + admin.getName() + ") ===");
            System.out.println("1. Add Doctor");
            System.out.println("2. Remove Doctor");
            System.out.println("3. View All Doctors");
            System.out.println("4. View All Appointments");
            System.out.println("5. Daily Appointment Report");
            System.out.println("6. Weekly Appointment Report");
            System.out.println("0. Logout");

            int choice = InputUtil.readIntInRange(scanner, "Choose an option: ", 0, 6);

            switch (choice) {
                case 1 -> handleAddDoctor();
                case 2 -> handleRemoveDoctor();
                case 3 -> handleViewAllDoctors();
                case 4 -> handleViewAllAppointments();
                case 5 -> handleDailyReport();
                case 6 -> handleWeeklyReport();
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
            printAppointments(appointments);
        } catch (SQLException e) {
            System.out.println("Database error while loading appointments: " + e.getMessage());
        }
    }

    private void handleDailyReport() {
        System.out.println("\n--- Daily Appointment Report ---");
        LocalDate date = InputUtil.readDate(scanner, "Enter date (YYYY-MM-DD): ");
        try {
            List<Appointment> appointments = reportService.getDailyReport(date);
            displayAndMaybeExportReport("Daily Report (" + date + ")",
                    appointments, "reports/daily_report_" + date + ".csv");
        } catch (SQLException e) {
            System.out.println("Database error while generating daily report: " + e.getMessage());
        }
    }

    private void handleWeeklyReport() {
        System.out.println("\n--- Weekly Appointment Report (7 Days) ---");
        LocalDate startDate = InputUtil.readDate(scanner, "Enter week start date (YYYY-MM-DD): ");
        LocalDate endDate = startDate.plusDays(6);
        try {
            List<Appointment> appointments = reportService.getWeeklyReport(startDate);
            displayAndMaybeExportReport("Weekly Report (" + startDate + " to " + endDate + ")",
                    appointments, "reports/weekly_report_" + startDate + ".csv");
        } catch (SQLException e) {
            System.out.println("Database error while generating weekly report: " + e.getMessage());
        }
    }

    private void displayAndMaybeExportReport(String title, List<Appointment> appointments, String defaultPath) {
        System.out.println("\n=== " + title + " ===");
        printAppointments(appointments);

        if (appointments.isEmpty()) {
            return;
        }

        int booked = 0;
        int completed = 0;
        int cancelled = 0;
        for (Appointment a : appointments) {
            if ("BOOKED".equalsIgnoreCase(a.getStatus())) {
                booked++;
            } else if ("COMPLETED".equalsIgnoreCase(a.getStatus())) {
                completed++;
            } else if ("CANCELLED".equalsIgnoreCase(a.getStatus())) {
                cancelled++;
            }
        }
        System.out.printf("Summary -> Total: %d | Booked: %d | Completed: %d | Cancelled: %d%n",
                appointments.size(), booked, completed, cancelled);

        System.out.print("Export this report to CSV? (y/n): ");
        String answer = scanner.nextLine().trim();
        if (!"y".equalsIgnoreCase(answer) && !"yes".equalsIgnoreCase(answer)) {
            return;
        }

        System.out.print("Enter CSV file path (press Enter for '" + defaultPath + "'): ");
        String customPath = scanner.nextLine().trim();
        String targetPath = customPath.isEmpty() ? defaultPath : customPath;

        try {
            reportService.exportToCsv(appointments, targetPath);
            System.out.println("Report exported successfully to: " + targetPath);
        } catch (IOException e) {
            System.out.println("Failed to write CSV file: " + e.getMessage());
        }
    }

    private void printAppointments(List<Appointment> appointments) {
        if (appointments.isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }
        for (Appointment a : appointments) {
            System.out.printf("Appt ID: %d | Date: %s %s-%s | Patient: %s | Doctor: %s (%s) | Status: %s%n",
                    a.getId(), a.getSlotDate(), a.getStartTime(), a.getEndTime(),
                    a.getPatientName(), a.getDoctorName(), a.getSpecialization(), a.getStatus());
        }
    }
}
