package com.hospital.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Represents a patient's appointment for a specific slot.
 * Maps to the 'appointments' table in the database.
 */
public class Appointment {

    // Core columns from the 'appointments' table
    private int id;
    private int patientId;
    private int slotId;
    private String status; // BOOKED, COMPLETED, or CANCELLED
    private LocalDateTime createdAt;

    // Optional fields populated from JOIN queries for display in console/reports
    private String patientName;
    private String doctorName;
    private String specialization;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;

    public Appointment() {
    }

    public Appointment(int patientId, int slotId, String status) {
        this.patientId = patientId;
        this.slotId = slotId;
        this.status = status;
    }

    public Appointment(int id, int patientId, int slotId, String status, LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.slotId = slotId;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPatientId() {
        return patientId;
    }

    public void setPatientId(int patientId) {
        this.patientId = patientId;
    }

    public int getSlotId() {
        return slotId;
    }

    public void setSlotId(int slotId) {
        this.slotId = slotId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public LocalDate getSlotDate() {
        return slotDate;
    }

    public void setSlotDate(LocalDate slotDate) {
        this.slotDate = slotDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    @Override
    public String toString() {
        return "Appointment{id=" + id
                + ", patientId=" + patientId
                + ", slotId=" + slotId
                + ", status='" + status + '\''
                + ", createdAt=" + createdAt + '}';
    }
}
