package com.hospital.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Utility class to load database settings from config.properties
 * and create JDBC connections to MySQL.
 */
public class DBConnection {

    private static final String CONFIG_FILE = "config.properties";
    private static final Properties properties = new Properties();

    // Load config.properties once when the class is loaded into memory
    static {
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                throw new RuntimeException("Could not find " + CONFIG_FILE + " in resources folder.");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load database configuration.", e);
        }
    }

    /**
     * Opens and returns a new connection to the MySQL database.
     */
    public static Connection getConnection() throws SQLException {
        String url = properties.getProperty("db.url");
        String username = properties.getProperty("db.username");
        String password = properties.getProperty("db.password");

        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Simple main method to verify that the database connection and seed data work.
     */
    public static void main(String[] args) {
        String query = "SELECT COUNT(*) AS total_users FROM users";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("Connected to MySQL successfully!");
            if (rs.next()) {
                System.out.println("Total users in database: " + rs.getInt("total_users"));
            }
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
        }
    }
}
