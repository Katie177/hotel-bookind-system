CREATE TABLE IF NOT EXISTS hotels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hotel_id BIGINT NOT NULL,
    number VARCHAR(50) NOT NULL,
    available BOOLEAN DEFAULT true,
    times_booked INT DEFAULT 0,
    FOREIGN KEY (hotel_id) REFERENCES hotels(id)
);

INSERT INTO hotels (name, address) VALUES ('Grand Hotel Prague', '123 Main Street, Prague, Czech Republic');
INSERT INTO hotels (name, address) VALUES ('Elegant Hotel Vienna', '456 Ringstrasse, Vienna, Austria');
INSERT INTO hotels (name, address) VALUES ('Modern Hotel Berlin', '789 Unter den Linden, Berlin, Germany');

INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '101', true, 0);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '102', true, 0);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '103', true, 1);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '104', true, 2);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (1, '105', true, 3);

INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '201', true, 0);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '202', true, 1);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '203', true, 2);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (2, '204', true, 4);

INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, '301', true, 0);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, '302', true, 1);
INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES (3, '303', true, 2);
