package com.hospital.dao;

import com.hospital.model.Doctor;
import com.hospital.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the 'doctors' table joined with 'users'.
 */
public class DoctorDAO {

    private final UserDAO userDAO = new UserDAO();

    /**
     * Adds a new doctor by inserting into 'users' and 'doctors' inside one transaction.
     * Returns the generated doctors.id, or -1 if insertion failed.
     */
    public int addDoctor(Doctor doctor) throws SQLException {
        String insertDoctorSql = "INSERT INTO doctors (user_id, specialization) VALUES (?, ?)";
        Connection conn = null;

        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Step 1: Create the login record in 'users'
            int userId = userDAO.createUser(conn, doctor);
            if (userId <= 0) {
                conn.rollback();
                return -1;
            }

            // Step 2: Create the profile record in 'doctors'
            try (PreparedStatement ps = conn.prepareStatement(insertDoctorSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setString(2, doctor.getSpecialization());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        int doctorId = keys.getInt(1);
                        doctor.setDoctorId(doctorId);
                        conn.commit();
                        return doctorId;
                    }
                }
            }

            conn.rollback();
            return -1;
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    /**
     * Removes a doctor by deleting their user account (cascades to 'doctors', 'slots', and 'appointments').
     */
    public boolean removeDoctor(int doctorId) throws SQLException {
        String findUserSql = "SELECT user_id FROM doctors WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(findUserSql)) {

            ps.setInt(1, doctorId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int userId = rs.getInt("user_id");
                    return userDAO.deleteUser(conn, userId);
                }
            }
        }
        return false;
    }

    /**
     * Finds a doctor by doctors.id.
     */
    public Doctor findByDoctorId(int doctorId) throws SQLException {
        String sql = "SELECT d.id AS doctor_id, d.user_id, d.specialization, "
                + "u.name, u.email, u.password_hash "
                + "FROM doctors d "
                + "JOIN users u ON d.user_id = u.id "
                + "WHERE d.id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDoctor(rs);
                }
            }
        }
        return null;
    }

    /**
     * Finds a doctor by users.id (used right after a doctor logs in).
     */
    public Doctor findByUserId(int userId) throws SQLException {
        String sql = "SELECT d.id AS doctor_id, d.user_id, d.specialization, "
                + "u.name, u.email, u.password_hash "
                + "FROM doctors d "
                + "JOIN users u ON d.user_id = u.id "
                + "WHERE d.user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDoctor(rs);
                }
            }
        }
        return null;
    }

    /**
     * Returns all doctors ordered by name.
     */
    public List<Doctor> findAllDoctors() throws SQLException {
        String sql = "SELECT d.id AS doctor_id, d.user_id, d.specialization, "
                + "u.name, u.email, u.password_hash "
                + "FROM doctors d "
                + "JOIN users u ON d.user_id = u.id "
                + "ORDER BY u.name";

        List<Doctor> doctors = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                doctors.add(mapRowToDoctor(rs));
            }
        }
        return doctors;
    }

    /**
     * Searches doctors by specialization (case-insensitive partial match).
     */
    public List<Doctor> findBySpecialization(String specialization) throws SQLException {
        String sql = "SELECT d.id AS doctor_id, d.user_id, d.specialization, "
                + "u.name, u.email, u.password_hash "
                + "FROM doctors d "
                + "JOIN users u ON d.user_id = u.id "
                + "WHERE LOWER(d.specialization) LIKE LOWER(?) "
                + "ORDER BY u.name";

        List<Doctor> doctors = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, "%" + specialization.trim() + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    doctors.add(mapRowToDoctor(rs));
                }
            }
        }
        return doctors;
    }

    private Doctor mapRowToDoctor(ResultSet rs) throws SQLException {
        return new Doctor(
                rs.getInt("user_id"),
                rs.getInt("doctor_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("specialization")
        );
    }
}
