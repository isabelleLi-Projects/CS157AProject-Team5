USE studyfinder;

-- Increase coordinate precision to 15 decimal places.

ALTER TABLE study_spots
    MODIFY COLUMN latitude DECIMAL(18,15) DEFAULT NULL,
    MODIFY COLUMN longitude DECIMAL(18,15) DEFAULT NULL;

ALTER TABLE buildings
    MODIFY COLUMN latitude DECIMAL(18,15) DEFAULT NULL,
    MODIFY COLUMN longitude DECIMAL(18,15) DEFAULT NULL;

-- Verify the updated column types.
SHOW COLUMNS FROM study_spots
WHERE Field IN ('latitude', 'longitude');

SHOW COLUMNS FROM buildings
WHERE Field IN ('latitude', 'longitude');