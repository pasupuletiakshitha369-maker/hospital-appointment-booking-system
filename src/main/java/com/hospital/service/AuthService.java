package com.hospital.service;

import com.hospital.dao.DoctorDAO;
import com.hospital.dao.UserDAO;
import com.hospital.exception.InvalidOperationException;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.User;
import com.hospital.util.PasswordUtil;

import java.sql.SQLException;

/**
 * Handles user login, patient registration, and admin doctor registration.
 */
public class AuthService {

    private final UserDAO userDAO;
    private final DoctorDAO doctorDAO;

    public AuthService() {
        this.userDAO = new UserDAO();
        this.doctorDAO = new DoctorDAO();
    }

    /**
     * Authenticates a user by email and plain-text password.
     * For doctors, returns the full Doctor object containing doctors.id.
     */
    public User login(String email, String password) throws InvalidOperationException, SQLException {
        User user = userDAO.findByEmail(email.trim());
        String passwordHash = PasswordUtil.hashPassword(password);

        if (user == null || !user.getPasswordHash().equals(passwordHash)) {
            throw new InvalidOperationException("Invalid email or password.");
        }

        if ("DOCTOR".equalsIgnoreCase(user.getRole())) {
            Doctor doctor = doctorDAO.findByUserId(user.getId());
            if (doctor == null) {
                throw new InvalidOperationException("Doctor profile not found for this user.");
            }
            return doctor;
        }
        return user;
    }

    /**
     * Registers a new patient after checking that the email is not already taken.
     */
    public Patient registerPatient(String name, String email, String password)
            throws InvalidOperationException, SQLException {
        String cleanEmail = email.trim();
        if (userDAO.emailExists(cleanEmail)) {
            throw new InvalidOperationException("An account with email '" + cleanEmail + "' already exists.");
        }

        String hash = PasswordUtil.hashPassword(password);
        Patient patient = new Patient(name.trim(), cleanEmail, hash);
        userDAO.createUser(patient);
        return patient;
    }

    /**
     * Registers a new doctor account (used by Admin) after checking email uniqueness.
     */
    public Doctor addDoctor(String name, String email, String password, String specialization)
            throws InvalidOperationException, SQLException {
        String cleanEmail = email.trim();
        if (userDAO.emailExists(cleanEmail)) {
            throw new InvalidOperationException("An account with email '" + cleanEmail + "' already exists.");
        }

        String hash = PasswordUtil.hashPassword(password);
        Doctor doctor = new Doctor(name.trim(), cleanEmail, hash, specialization.trim());
        doctorDAO.addDoctor(doctor);
        return doctor;
    }
}
