package com.hospital.service;

import com.hospital.dao.AppointmentDAO;
import com.hospital.model.Appointment;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Generates daily and weekly appointment reports and exports them to CSV files.
 */
public class ReportService {

    private final AppointmentDAO appointmentDAO;

    public ReportService() {
        this(new AppointmentDAO());
    }

    public ReportService(AppointmentDAO appointmentDAO) {
        this.appointmentDAO = appointmentDAO;
    }

    /**
     * Fetches all appointments scheduled on a specific date.
     */
    public List<Appointment> getDailyReport(LocalDate date) throws SQLException {
        return appointmentDAO.findByDate(date);
    }

    /**
     * Fetches all appointments for a 7-day window starting on startDate (inclusive).
     */
    public List<Appointment> getWeeklyReport(LocalDate startDate) throws SQLException {
        LocalDate endDate = startDate.plusDays(6);
        return appointmentDAO.findByDateRange(startDate, endDate);
    }

    /**
     * Exports a list of appointments to a CSV file, safely escaping commas and quotes.
     */
    public void exportToCsv(List<Appointment> appointments, String filePath) throws IOException {
        Path path = Path.of(filePath);
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write("Appointment ID,Date,Start Time,End Time,Patient Name,Doctor Name,Specialization,Status");
            writer.newLine();

            for (Appointment a : appointments) {
                String line = String.join(",",
                        String.valueOf(a.getId()),
                        escapeCsv(a.getSlotDate() != null ? a.getSlotDate().toString() : ""),
                        escapeCsv(a.getStartTime() != null ? a.getStartTime().toString() : ""),
                        escapeCsv(a.getEndTime() != null ? a.getEndTime().toString() : ""),
                        escapeCsv(a.getPatientName()),
                        escapeCsv(a.getDoctorName()),
                        escapeCsv(a.getSpecialization()),
                        escapeCsv(a.getStatus())
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    /**
     * Wraps a CSV cell in double quotes if it contains commas, quotes, or line breaks.
     */
    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
