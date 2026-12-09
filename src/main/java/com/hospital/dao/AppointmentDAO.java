package com.hospital.dao;

import com.hospital.model.Appointment;
import com.hospital.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the 'appointments' table.
 */
public class AppointmentDAO {

    private static final String BASE_SELECT_SQL =
            "SELECT a.id, a.patient_id, a.slot_id, a.status, a.created_at, "
            + "pu.name AS patient_name, du.name AS doctor_name, d.specialization, "
            + "s.slot_date, s.start_time, s.end_time "
            + "FROM appointments a "
            + "JOIN users pu ON a.patient_id = pu.id "
            + "JOIN slots s ON a.slot_id = s.id "
            + "JOIN doctors d ON s.doctor_id = d.id "
            + "JOIN users du ON d.user_id = du.id ";

    /**
     * Inserts a new appointment using its own connection.
     */
    public int createAppointment(Appointment appointment) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return createAppointment(conn, appointment);
        }
    }

    /**
     * Inserts a new appointment using an existing connection (for transactions).
     */
    public int createAppointment(Connection conn, Appointment appointment) throws SQLException {
        String sql = "INSERT INTO appointments (patient_id, slot_id, status) VALUES (?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, appointment.getPatientId());
            ps.setInt(2, appointment.getSlotId());
            ps.setString(3, appointment.getStatus());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    appointment.setId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    /**
     * Finds an appointment with full joined details using its own connection.
     */
    public Appointment findById(int appointmentId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return findById(conn, appointmentId);
        }
    }

    /**
     * Finds an appointment with full joined details using an existing connection.
     */
    public Appointment findById(Connection conn, int appointmentId) throws SQLException {
        String sql = BASE_SELECT_SQL + "WHERE a.id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToAppointment(rs);
                }
            }
        }
        return null;
    }

    /**
     * Returns all appointments for a specific patient, newest slot first.
     */
    public List<Appointment> findByPatientId(int patientId) throws SQLException {
        String sql = BASE_SELECT_SQL + "WHERE a.patient_id = ? ORDER BY s.slot_date DESC, s.start_time DESC";
        List<Appointment> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, patientId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        }
        return list;
    }

    /**
     * Returns all appointments for a specific doctor.
     */
    public List<Appointment> findByDoctorId(int doctorId) throws SQLException {
        String sql = BASE_SELECT_SQL + "WHERE d.id = ? ORDER BY s.slot_date, s.start_time";
        List<Appointment> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        }
        return list;
    }

    /**
     * Returns all appointments across the hospital (for Admin view).
     */
    public List<Appointment> findAll() throws SQLException {
        String sql = BASE_SELECT_SQL + "ORDER BY s.slot_date DESC, s.start_time DESC";
        List<Appointment> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToAppointment(rs));
            }
        }
        return list;
    }

    /**
     * Returns all appointments for a given date (used for daily reports).
     */
    public List<Appointment> findByDate(LocalDate date) throws SQLException {
        String sql = BASE_SELECT_SQL + "WHERE s.slot_date = ? ORDER BY s.start_time";
        List<Appointment> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(date));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        }
        return list;
    }

    /**
     * Returns all appointments within an inclusive date range (used for weekly reports).
     */
    public List<Appointment> findByDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {
        String sql = BASE_SELECT_SQL
                + "WHERE s.slot_date BETWEEN ? AND ? ORDER BY s.slot_date, s.start_time";
        List<Appointment> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(startDate));
            ps.setDate(2, Date.valueOf(endDate));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        }
        return list;
    }

    /**
     * Updates the status (BOOKED, COMPLETED, CANCELLED) using its own connection.
     */
    public boolean updateStatus(int appointmentId, String status) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return updateStatus(conn, appointmentId, status);
        }
    }

    /**
     * Updates the status using an existing connection (for transactions).
     */
    public boolean updateStatus(Connection conn, int appointmentId, String status) throws SQLException {
        String sql = "UPDATE appointments SET status = ? WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Updates the slot assigned to an appointment using its own connection.
     */
    public boolean updateSlot(int appointmentId, int newSlotId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return updateSlot(conn, appointmentId, newSlotId);
        }
    }

    /**
     * Updates the slot assigned to an appointment using an existing connection (for transactions).
     */
    public boolean updateSlot(Connection conn, int appointmentId, int newSlotId) throws SQLException {
        String sql = "UPDATE appointments SET slot_id = ? WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newSlotId);
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Checks if a patient already has an active BOOKED appointment overlapping the given date and time.
     */
    public boolean hasPatientAppointmentAtTime(Connection conn, int patientId,
                                               LocalDate slotDate, LocalTime startTime, LocalTime endTime)
            throws SQLException {
        return hasPatientAppointmentAtTime(conn, patientId, slotDate, startTime, endTime, -1);
    }

    /**
     * Checks if a patient already has an active BOOKED appointment overlapping the given date and time,
     * optionally excluding one appointment ID (used when rescheduling an existing appointment).
     */
    public boolean hasPatientAppointmentAtTime(Connection conn, int patientId,
                                               LocalDate slotDate, LocalTime startTime, LocalTime endTime,
                                               int excludeAppointmentId)
            throws SQLException {
        String sql = "SELECT 1 FROM appointments a "
                + "JOIN slots s ON a.slot_id = s.id "
                + "WHERE a.patient_id = ? "
                + "AND a.status = 'BOOKED' "
                + "AND a.id <> ? "
                + "AND s.slot_date = ? "
                + "AND s.start_time < ? "
                + "AND s.end_time > ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, excludeAppointmentId);
            ps.setDate(3, Date.valueOf(slotDate));
            ps.setTime(4, Time.valueOf(endTime));
            ps.setTime(5, Time.valueOf(startTime));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Appointment mapRowToAppointment(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        Appointment appointment = new Appointment(
                rs.getInt("id"),
                rs.getInt("patient_id"),
                rs.getInt("slot_id"),
                rs.getString("status"),
                createdTs != null ? createdTs.toLocalDateTime() : null
        );
        appointment.setPatientName(rs.getString("patient_name"));
        appointment.setDoctorName(rs.getString("doctor_name"));
        appointment.setSpecialization(rs.getString("specialization"));
        appointment.setSlotDate(rs.getDate("slot_date").toLocalDate());
        appointment.setStartTime(rs.getTime("start_time").toLocalTime());
        appointment.setEndTime(rs.getTime("end_time").toLocalTime());
        return appointment;
    }
}
