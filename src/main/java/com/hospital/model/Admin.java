package com.hospital.model;

/**
 * Represents an Admin user. Inherits common user fields from User.
 */
public class Admin extends User {

    public Admin() {
        setRole("ADMIN");
    }

    public Admin(String name, String email, String passwordHash) {
        super(name, email, passwordHash, "ADMIN");
    }

    public Admin(int id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash, "ADMIN");
    }

    @Override
    public String toString() {
        return "Admin{id=" + getId() + ", name='" + getName() + "', email='" + getEmail() + "'}";
    }
}
