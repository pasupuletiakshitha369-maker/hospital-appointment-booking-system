package com.hospital.dao;

import com.hospital.model.Slot;
import com.hospital.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the 'slots' table.
 */
public class SlotDAO {

    /**
     * Inserts a new time slot for a doctor and returns the generated slot ID.
     */
    public int addSlot(Slot slot) throws SQLException {
        String sql = "INSERT INTO slots (doctor_id, slot_date, start_time, end_time, is_booked) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, slot.getDoctorId());
            ps.setDate(2, Date.valueOf(slot.getSlotDate()));
            ps.setTime(3, Time.valueOf(slot.getStartTime()));
            ps.setTime(4, Time.valueOf(slot.getEndTime()));
            ps.setBoolean(5, slot.isBooked());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    slot.setId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    /**
     * Finds a slot by ID using its own connection.
     */
    public Slot findById(int slotId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return findById(conn, slotId);
        }
    }

    /**
     * Finds a slot by ID using an existing connection.
     */
    public Slot findById(Connection conn, int slotId) throws SQLException {
        String sql = "SELECT id, doctor_id, slot_date, start_time, end_time, is_booked "
                + "FROM slots WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slotId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToSlot(rs);
                }
            }
        }
        return null;
    }

    /**
     * Finds and locks a slot row (FOR UPDATE) inside a transaction to prevent double booking.
     */
    public Slot findByIdForUpdate(Connection conn, int slotId) throws SQLException {
        String sql = "SELECT id, doctor_id, slot_date, start_time, end_time, is_booked "
                + "FROM slots WHERE id = ? FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slotId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToSlot(rs);
                }
            }
        }
        return null;
    }

    /**
     * Returns all upcoming unbooked slots for a specific doctor.
     */
    public List<Slot> findAvailableSlotsByDoctor(int doctorId) throws SQLException {
        String sql = "SELECT id, doctor_id, slot_date, start_time, end_time, is_booked "
                + "FROM slots "
                + "WHERE doctor_id = ? AND is_booked = FALSE "
                + "AND (slot_date > CURDATE() OR (slot_date = CURDATE() AND start_time > CURTIME())) "
                + "ORDER BY slot_date, start_time";

        List<Slot> slots = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    slots.add(mapRowToSlot(rs));
                }
            }
        }
        return slots;
    }

    /**
     * Returns all slots (booked and unbooked) created for a doctor.
     */
    public List<Slot> findSlotsByDoctor(int doctorId) throws SQLException {
        String sql = "SELECT id, doctor_id, slot_date, start_time, end_time, is_booked "
                + "FROM slots WHERE doctor_id = ? ORDER BY slot_date, start_time";

        List<Slot> slots = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    slots.add(mapRowToSlot(rs));
                }
            }
        }
        return slots;
    }

    /**
     * Updates a slot's booked flag using its own connection.
     */
    public boolean updateSlotBookedStatus(int slotId, boolean booked) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return updateSlotBookedStatus(conn, slotId, booked);
        }
    }

    /**
     * Updates a slot's booked flag using an existing connection (for transactions).
     */
    public boolean updateSlotBookedStatus(Connection conn, int slotId, boolean booked) throws SQLException {
        String sql = "UPDATE slots SET is_booked = ? WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, booked);
            ps.setInt(2, slotId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Checks if the doctor already has an identical slot on that date and time.
     */
    public boolean existsDuplicateSlot(int doctorId, LocalDate slotDate, LocalTime startTime, LocalTime endTime)
            throws SQLException {
        String sql = "SELECT 1 FROM slots "
                + "WHERE doctor_id = ? AND slot_date = ? AND start_time = ? AND end_time = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(slotDate));
            ps.setTime(3, Time.valueOf(startTime));
            ps.setTime(4, Time.valueOf(endTime));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Slot mapRowToSlot(ResultSet rs) throws SQLException {
        return new Slot(
                rs.getInt("id"),
                rs.getInt("doctor_id"),
                rs.getDate("slot_date").toLocalDate(),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getBoolean("is_booked")
        );
    }
}
