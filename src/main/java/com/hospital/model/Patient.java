package com.hospital.model;

/**
 * Represents a Patient user. Inherits common user fields from User.
 */
public class Patient extends User {

    public Patient() {
        setRole("PATIENT");
    }

    public Patient(String name, String email, String passwordHash) {
        super(name, email, passwordHash, "PATIENT");
    }

    public Patient(int id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash, "PATIENT");
    }

    @Override
    public String toString() {
        return "Patient{id=" + getId() + ", name='" + getName() + "', email='" + getEmail() + "'}";
    }
}
