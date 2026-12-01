-- SJSU StudyFinder: campus study spots, December 2026
-- Run after the existing schema and sample data migrations.
-- Building coordinates are approximate map points, not measured GPS.
-- SH: Sweeney Courtyard; CL: nearby Olympic Black Power Statue (proxy).
-- Demo spots excluded: ENG second floor and DH outdoor area.
USE studyfinder;
START TRANSACTION;

INSERT INTO buildings (acronym, building_name, latitude, longitude)
VALUES ('SWC','Student Wellness Center',37.33478,-121.88133),
       ('MH','MacQuarrie Hall',37.33352,-121.88181),
       ('DH','Duncan Hall',37.33253,-121.88218),
       ('CL','Clark Hall',37.335495,-121.882556),
       ('SH','Sweeney Hall',37.33393,-121.88098)
ON DUPLICATE KEY UPDATE
 latitude = COALESCE(buildings.latitude, VALUES(latitude)),
 longitude = COALESCE(buildings.longitude, VALUES(longitude));

DROP TEMPORARY TABLE IF EXISTS campus_spot_seed;
CREATE TEMPORARY TABLE campus_spot_seed (
 acronym VARCHAR(10) NOT NULL,
 spot_name VARCHAR(100) NOT NULL,
 location_details VARCHAR(100) NOT NULL,
 access_type VARCHAR(45) NOT NULL,
 capacity INT NOT NULL,
 description VARCHAR(255) NOT NULL,
 photo_path VARCHAR(255) NOT NULL,
 has_outlets TINYINT NOT NULL,
 is_quiet TINYINT NOT NULL,
 food_nearby TINYINT NOT NULL,
 PRIMARY KEY (acronym, spot_name)
);
INSERT INTO campus_spot_seed VALUES
('SU','Starbucks Study Area','Basement (Level -1), near Starbucks','Public access',30,'Seating area with tables, chairs, and sofas. Background music can be a little loud.','su_starbucks.jpg',1,0,1),
('SU','First Floor Study Area','First floor','Public access',20,'A quiet study area with tables, chairs, and cushioned bench seating.','su_first_floor.jpg',1,1,0),
('SU','Food Court','First floor, food court','Public access',100,'A spacious dining area with tables and chairs. It can get noisy during busy meal times.','su_food_court.jpg',1,0,1),
('ENG','Third Floor Study Area','Third floor, near elevators and restrooms','Student access',25,'Individual study desks and shared tables. Elevator sounds and restroom doors can cause noise.','eng_third_floor.jpg',1,0,0),
('SWC','Outdoor Study Area','Outside the Student Wellness Center','Public access',12,'Outdoor tables with umbrellas and benches. The area can be noisy.','swc_outdoor.jpg',0,0,0),
('MH','Outdoor Study Area','Outside MacQuarrie Hall','Public access',20,'Outdoor seating area. Noise from people walking nearby can be distracting.','mh_outdoor.jpg',0,0,0),
('SH','Outdoor Courtyard','Outdoor courtyard','Public access',30,'An open courtyard with picnic tables, benches, and trees. It can be noisy due to passing pedestrians.','sh_outdoor_courtyard.jpg',0,0,0),
('KING','Outdoor Study Area','Outside the library','Public access',24,'Outdoor seating area. It can be noisy due to people walking nearby.','king_outdoor.jpg',0,0,0),
('KING','Second Floor Study Area','Second floor','Public access',150,'A quiet indoor study area with Wi-Fi and electrical outlets.','king_second_floor.jpg',1,1,0),
('CL','Outdoor Study Area','Outside Clark Hall','Public access',20,'Outdoor seating area. It can get noisy when classes end.','cl_outdoor.jpg',0,0,0);

INSERT INTO study_spots (building_id, spot_name, location_details, access_type, capacity, description, is_active, created_at, latitude, longitude, photo_path, suggested_by, suggestion_status)
SELECT b.building_id, t.spot_name, t.location_details, t.access_type, t.capacity, t.description, 1, NOW(), b.latitude, b.longitude, t.photo_path, NULL, NULL
FROM campus_spot_seed t JOIN buildings b ON b.acronym=t.acronym
WHERE NOT EXISTS (SELECT 1 FROM study_spots s WHERE s.building_id=b.building_id AND s.spot_name=t.spot_name);

INSERT INTO provides (spot_id, amenity_id, notes)
SELECT s.spot_id, a.amenity_id, NULL
FROM campus_spot_seed t
JOIN buildings b ON b.acronym=t.acronym
JOIN study_spots s ON s.building_id=b.building_id AND s.spot_name=t.spot_name
JOIN amenities a ON (a.amenity_name='Wi-Fi' OR (t.has_outlets=1 AND a.amenity_name='Electrical Outlets') OR (t.is_quiet=1 AND a.amenity_name='Quiet Area') OR (t.food_nearby=1 AND a.amenity_name='Food Nearby'))
WHERE s.photo_path=t.photo_path
AND NOT EXISTS (SELECT 1 FROM provides p WHERE p.spot_id=s.spot_id AND p.amenity_id=a.amenity_id);

-- Verify the 10 rows before committing. Missing coordinates should be corrected.
SELECT b.acronym,s.spot_id,s.spot_name,s.capacity,s.latitude,s.longitude,s.photo_path
FROM campus_spot_seed t JOIN buildings b ON b.acronym=t.acronym
JOIN study_spots s ON s.building_id=b.building_id AND s.spot_name=t.spot_name
ORDER BY b.acronym,s.spot_name;
SELECT COUNT(*) AS matching_spots, SUM(s.capacity) AS total_capacity,
 SUM(s.latitude IS NULL OR s.longitude IS NULL) AS missing_coordinates
FROM campus_spot_seed t JOIN buildings b ON b.acronym=t.acronym
JOIN study_spots s ON s.building_id=b.building_id AND s.spot_name=t.spot_name;
DROP TEMPORARY TABLE campus_spot_seed;
COMMIT;
-- Additional library photo is intentionally excluded: spot_photos requires
-- a valid uploader user_id, which may differ between team databases.
