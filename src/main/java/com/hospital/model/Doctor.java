package com.hospital.model;

/**
 * Represents a Doctor user.
 * Inherits user fields (users.id, name, email, passwordHash, role) from User,
 * and adds doctor-specific fields from the 'doctors' table.
 */
public class Doctor extends User {

    // Primary key from the 'doctors' table (inherited 'id' is from 'users' table)
    private int doctorId;
    private String specialization;

    public Doctor() {
        setRole("DOCTOR");
    }

    public Doctor(String name, String email, String passwordHash, String specialization) {
        super(name, email, passwordHash, "DOCTOR");
        this.specialization = specialization;
    }

    public Doctor(int userId, int doctorId, String name, String email, String passwordHash, String specialization) {
        super(userId, name, email, passwordHash, "DOCTOR");
        this.doctorId = doctorId;
        this.specialization = specialization;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    @Override
    public String toString() {
        return "Doctor{doctorId=" + doctorId
                + ", userId=" + getId()
                + ", name='" + getName() + '\''
                + ", specialization='" + specialization + '\''
                + ", email='" + getEmail() + "'}";
    }
}
