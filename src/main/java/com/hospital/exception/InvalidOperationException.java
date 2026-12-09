package com.hospital.exception;

/**
 * Thrown when a business rule blocks an operation
 * (e.g., cancelling a completed appointment or overlapping patient bookings).
 */
public class InvalidOperationException extends Exception {

    public InvalidOperationException(String message) {
        super(message);
    }

    public InvalidOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
