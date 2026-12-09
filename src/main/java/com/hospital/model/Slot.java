package com.hospital.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Represents an available or booked time slot for a doctor.
 * Maps to the 'slots' table in the database.
 */
public class Slot {

    private int id;
    private int doctorId;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean booked;

    public Slot() {
    }

    public Slot(int doctorId, LocalDate slotDate, LocalTime startTime, LocalTime endTime, boolean booked) {
        this.doctorId = doctorId;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.booked = booked;
    }

    public Slot(int id, int doctorId, LocalDate slotDate, LocalTime startTime, LocalTime endTime, boolean booked) {
        this.id = id;
        this.doctorId = doctorId;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.booked = booked;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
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

    public boolean isBooked() {
        return booked;
    }

    public void setBooked(boolean booked) {
        this.booked = booked;
    }

    @Override
    public String toString() {
        return "Slot{id=" + id
                + ", doctorId=" + doctorId
                + ", date=" + slotDate
                + ", time=" + startTime + "-" + endTime
                + ", booked=" + booked + '}';
    }
}
