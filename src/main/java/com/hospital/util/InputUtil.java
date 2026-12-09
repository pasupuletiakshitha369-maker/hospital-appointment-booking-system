package com.hospital.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Utility class for safe console input reading and validation.
 * Reads full lines with nextLine() so invalid inputs never crash the menu loop.
 */
public class InputUtil {

    /**
     * Keeps prompting until the user enters a valid integer.
     */
    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter digits only.");
            }
        }
    }

    /**
     * Keeps prompting until the user enters an integer between min and max (inclusive).
     */
    public static int readIntInRange(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            int value = readInt(scanner, prompt);
            if (value >= min && value <= max) {
                return value;
            }
            System.out.println("Please enter a number between " + min + " and " + max + ".");
        }
    }

    /**
     * Keeps prompting until the user enters non-blank text.
     */
    public static String readNonEmptyString(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    /**
     * Keeps prompting until the user enters a basic valid email format.
     */
    public static String readEmail(Scanner scanner, String prompt) {
        while (true) {
            String email = readNonEmptyString(scanner, prompt);
            int atIndex = email.indexOf('@');
            int dotIndex = email.lastIndexOf('.');
            if (atIndex > 0 && dotIndex > atIndex + 1 && dotIndex < email.length() - 1 && !email.contains(" ")) {
                return email;
            }
            System.out.println("Invalid email format. Example: name@example.com");
        }
    }

    /**
     * Keeps prompting until the user enters a valid date in YYYY-MM-DD format.
     */
    public static LocalDate readDate(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use YYYY-MM-DD (example: 2026-12-15).");
            }
        }
    }

    /**
     * Keeps prompting until the user enters a valid time in HH:MM (24-hour) format.
     */
    public static LocalTime readTime(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return LocalTime.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid time format. Please use HH:MM in 24-hour format (example: 14:30).");
            }
        }
    }
}
