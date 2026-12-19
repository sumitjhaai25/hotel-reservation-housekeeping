DROP DATABASE IF EXISTS hotel_db;
CREATE DATABASE hotel_db;
USE hotel_db;

CREATE TABLE IF NOT EXISTS room_types (
    room_type_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    base_rate DECIMAL(10, 2) NOT NULL,
    max_occupancy INT NOT NULL,
    CONSTRAINT chk_room_type_rate CHECK (base_rate > 0),
    CONSTRAINT chk_room_type_occupancy CHECK (max_occupancy >= 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rooms (
    room_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_number VARCHAR(20) NOT NULL UNIQUE,
    floor INT NOT NULL,
    room_type_id BIGINT NOT NULL,
    room_status VARCHAR(30) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_room_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(room_type_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS guests (
    guest_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    guest_code VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(150),
    address VARCHAR(300),
    identity_type VARCHAR(50),
    identity_reference VARCHAR(100)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservations (
    reservation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_number VARCHAR(30) NOT NULL UNIQUE,
    guest_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    guest_count INT NOT NULL,
    booking_status VARCHAR(30) NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_reservation_guest FOREIGN KEY (guest_id) REFERENCES guests(guest_id),
    CONSTRAINT fk_reservation_room FOREIGN KEY (room_id) REFERENCES rooms(room_id),
    CONSTRAINT chk_reservation_dates CHECK (check_out_date > check_in_date),
    CONSTRAINT chk_reservation_guests CHECK (guest_count >= 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS housekeeping_tasks (
    task_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT NOT NULL,
    reservation_id BIGINT NULL,
    task_date DATETIME NOT NULL,
    task_type VARCHAR(40) NOT NULL,
    assigned_to VARCHAR(100),
    task_status VARCHAR(30) NOT NULL,
    remarks VARCHAR(500),
    CONSTRAINT fk_task_room FOREIGN KEY (room_id) REFERENCES rooms(room_id),
    CONSTRAINT fk_task_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(reservation_id)
) ENGINE=InnoDB;
