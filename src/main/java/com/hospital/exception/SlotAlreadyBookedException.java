package com.hospital.exception;

/**
 * Thrown when a user tries to book or reschedule into a slot that is already booked.
 */
public class SlotAlreadyBookedException extends Exception {

    public SlotAlreadyBookedException(String message) {
        super(message);
    }

    public SlotAlreadyBookedException(String message, Throwable cause) {
        super(message, cause);
    }
}
