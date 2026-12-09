package com.hospital.dao;

import com.hospital.model.Admin;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.User;
import com.hospital.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Data Access Object for the 'users' table.
 * Handles CRUD and lookup queries for Admin, Doctor, and Patient accounts.
 */
public class UserDAO {

    /**
     * Inserts a new user using its own database connection.
     */
    public int createUser(User user) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return createUser(conn, user);
        }
    }

    /**
     * Inserts a new user using an existing connection (useful inside transactions).
     */
    public int createUser(Connection conn, User user) throws SQLException {
        String sql = "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    user.setId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    /**
     * Finds a user by email address (used for login and duplicate email checks).
     */
    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT id, name, email, password_hash, role FROM users WHERE email = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    /**
     * Finds a user by their primary key ID.
     */
    public User findById(int id) throws SQLException {
        String sql = "SELECT id, name, email, password_hash, role FROM users WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    /**
     * Checks whether an email address is already registered.
     */
    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Deletes a user by ID using its own database connection.
     */
    public boolean deleteUser(int userId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return deleteUser(conn, userId);
        }
    }

    /**
     * Deletes a user by ID using an existing connection.
     */
    public boolean deleteUser(Connection conn, int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Maps a ResultSet row to the matching User subclass based on role.
     */
    private User mapRowToUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String passwordHash = rs.getString("password_hash");
        String role = rs.getString("role");

        if ("ADMIN".equalsIgnoreCase(role)) {
            return new Admin(id, name, email, passwordHash);
        } else if ("PATIENT".equalsIgnoreCase(role)) {
            return new Patient(id, name, email, passwordHash);
        } else if ("DOCTOR".equalsIgnoreCase(role)) {
            Doctor doctor = new Doctor();
            doctor.setId(id);
            doctor.setName(name);
            doctor.setEmail(email);
            doctor.setPasswordHash(passwordHash);
            return doctor;
        }
        return new User(id, name, email, passwordHash, role);
    }
}
