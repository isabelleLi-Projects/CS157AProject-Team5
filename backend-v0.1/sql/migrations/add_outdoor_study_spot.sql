USE studyfinder;

-- Adds one outdoor study spot (Tower Lawn) open 24 hours every day.
-- Safe to re-run: INSERT IGNORE skips rows that already exist.

INSERT IGNORE INTO buildings (building_id, acronym, building_name, latitude, longitude, photo_path) VALUES
(16, 'TL', 'Tower Lawn', 37.335400, -121.883500, NULL);

INSERT IGNORE INTO building_hours (building_id, day_of_week, opening_time, closing_time) VALUES
(16, 'Monday', '00:00:00', '23:59:00'),
(16, 'Tuesday', '00:00:00', '23:59:00'),
(16, 'Wednesday', '00:00:00', '23:59:00'),
(16, 'Thursday', '00:00:00', '23:59:00'),
(16, 'Friday', '00:00:00', '23:59:00'),
(16, 'Saturday', '00:00:00', '23:59:00'),
(16, 'Sunday', '00:00:00', '23:59:00');

INSERT IGNORE INTO study_spots
(spot_id, building_id, spot_name, location_details, access_type, capacity, description, is_active, created_at, latitude, longitude, photo_path) VALUES
(16, 16, 'Tower Lawn Outdoor Seating', 'Open lawn', 'Public access', 100, 'Outdoor lawn seating, open around the clock.', 1, '2026-12-01 09:00:00', 37.335400, -121.883500, NULL);
