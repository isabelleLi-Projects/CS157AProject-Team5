-- Add Duncan Hall outdoor study spot.
-- Prerequisite: run add_campus_study_spots.sql first.
-- Photo: assets/study_spots/duncan hall.jpg
USE studyfinder;

START TRANSACTION;

INSERT INTO study_spots (
    building_id, spot_name, location_details, access_type,
    capacity, description, is_active, created_at,
    latitude, longitude, photo_path
)
SELECT
    b.building_id,
    'Outdoor Study Area',
    'Outside Duncan Hall',
    'Public access',
    24,
    'An outdoor seating area with tables and chairs. It can be noisy due to people walking nearby.',
    1,
    NOW(),
    b.latitude,
    b.longitude,
    'duncan hall.jpg'
FROM buildings b
WHERE b.acronym = 'DH'
AND NOT EXISTS (
    SELECT 1 FROM study_spots s
    WHERE s.building_id = b.building_id
    AND s.spot_name = 'Outdoor Study Area'
);

-- Repair missing timestamps from the previous migration, if necessary.
UPDATE study_spots s
JOIN buildings b ON s.building_id = b.building_id
SET s.created_at = NOW()
WHERE b.acronym = 'DH'
AND s.spot_name = 'Outdoor Study Area'
AND s.created_at IS NULL;

-- Add Wi-Fi without duplicating existing associations.
INSERT INTO provides (spot_id, amenity_id)
SELECT s.spot_id, a.amenity_id
FROM study_spots s
JOIN buildings b ON s.building_id = b.building_id
JOIN amenities a ON a.amenity_name = 'Wi-Fi'
WHERE b.acronym = 'DH'
AND s.spot_name = 'Outdoor Study Area'
AND NOT EXISTS (
    SELECT 1 FROM provides p
    WHERE p.spot_id = s.spot_id
    AND p.amenity_id = a.amenity_id
);

COMMIT;

-- Verify the new study spot and its amenities.
SELECT b.acronym, s.spot_id, s.spot_name, s.capacity,
       s.access_type, s.is_active, s.created_at,
       s.latitude, s.longitude, s.photo_path,
       GROUP_CONCAT(a.amenity_name ORDER BY a.amenity_id SEPARATOR ', ') AS amenities
FROM study_spots s
JOIN buildings b ON s.building_id = b.building_id
LEFT JOIN provides p ON p.spot_id = s.spot_id
LEFT JOIN amenities a ON a.amenity_id = p.amenity_id
WHERE b.acronym = 'DH'
AND s.spot_name = 'Outdoor Study Area'
GROUP BY b.acronym, s.spot_id, s.spot_name, s.capacity,
         s.access_type, s.is_active, s.created_at,
         s.latitude, s.longitude, s.photo_path;
