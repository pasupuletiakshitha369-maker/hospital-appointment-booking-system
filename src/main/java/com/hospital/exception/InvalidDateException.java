package com.hospital.exception;

/**
 * Thrown when a user tries to create or book a slot with a past or invalid date/time.
 */
public class InvalidDateException extends Exception {

    public InvalidDateException(String message) {
        super(message);
    }

    public InvalidDateException(String message, Throwable cause) {
        super(message, cause);
    }
}
