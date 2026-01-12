CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    booking_id_correlation VARCHAR(255) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

INSERT INTO users (username, password, role) VALUES ('john_user', '$2a$10$slYQmyNdGzin7olVN3p5aOubOrqDVpsx/bz.OnKV8xbEKlVRjRQpC', 'USER');
INSERT INTO users (username, password, role) VALUES ('jane_admin', '$2a$10$slYQmyNdGzin7olVN3p5aOubOrqDVpsx/bz.OnKV8xbEKlVRjRQpC', 'ADMIN');
INSERT INTO users (username, password, role) VALUES ('bob_user', '$2a$10$slYQmyNdGzin7olVN3p5aOubOrqDVpsx/bz.OnKV8xbEKlVRjRQpC', 'USER');
