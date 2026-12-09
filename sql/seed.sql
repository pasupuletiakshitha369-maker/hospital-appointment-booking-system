-- Sample seed data for Hospital Appointment Booking System
-- Passwords (before SHA-256 hashing):
--   Admin   : admin123
--   Doctors : doctor123
--   Patients: patient123

USE hospital_db;

-- Insert sample users (1 Admin, 3 Doctors, 2 Patients)
INSERT INTO users (id, name, email, password_hash, role) VALUES
(1, 'System Admin', 'admin@hospital.com', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN'),
(2, 'Dr. Aarav Sharma', 'dr.sharma@hospital.com', 'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(3, 'Dr. Meera Patel', 'dr.patel@hospital.com', 'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(4, 'Dr. Rohan Nair', 'dr.nair@hospital.com', 'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(5, 'Rahul Verma', 'rahul@example.com', 'd4587ea9ead060c13fd994f21ecfa7926272a78854a2c20136b10a3c9e53e71e', 'PATIENT'),
(6, 'Ananya Iyer', 'ananya@example.com', 'd4587ea9ead060c13fd994f21ecfa7926272a78854a2c20136b10a3c9e53e71e', 'PATIENT');

-- Insert doctor profiles linked to doctor users
INSERT INTO doctors (id, user_id, specialization) VALUES
(1, 2, 'Cardiology'),
(2, 3, 'Dermatology'),
(3, 4, 'Orthopedics');

-- Insert sample time slots (uses relative dates so future slots stay valid)
INSERT INTO slots (id, doctor_id, slot_date, start_time, end_time, is_booked) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00', '10:30:00', TRUE),
(2, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00:00', '09:30:00', TRUE),
(3, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:30:00', '10:00:00', FALSE),
(4, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '11:00:00', '11:30:00', FALSE),
(5, 2, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '14:00:00', '14:30:00', TRUE),
(6, 3, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '16:00:00', '16:30:00', FALSE);

-- Insert sample appointments covering BOOKED, COMPLETED, and CANCELLED states
INSERT INTO appointments (id, patient_id, slot_id, status) VALUES
(1, 5, 1, 'COMPLETED'),
(2, 5, 2, 'BOOKED'),
(3, 6, 5, 'BOOKED'),
(4, 6, 4, 'CANCELLED');
