USE studyfinder;
-- Run this if your `buildings` table already exists (new installs get this from schema.sql).
-- Adds a per-building location and photo, separate from study_spots.latitude/longitude/photo_path,
-- so a building can show a map pin and photo even before any study spot is added inside it.
-- Coordinates read from Google Maps per building; photo_path points at a real Wikimedia Commons
-- photo for the buildings that have one (see sql/building_photos/SOURCES.md), NULL otherwise.
ALTER TABLE `buildings`
  ADD COLUMN `latitude` decimal(18,15) DEFAULT NULL AFTER `building_name`,
  ADD COLUMN `longitude` decimal(18,15) DEFAULT NULL AFTER `latitude`,
  ADD COLUMN `photo_path` varchar(255) DEFAULT NULL AFTER `longitude`;

UPDATE `buildings` SET `latitude` = 37.335483, `longitude` = -121.885000, `photo_path` = 'king_library.jpg' WHERE `acronym` = 'KING';
UPDATE `buildings` SET `latitude` = 37.336128, `longitude` = -121.881477 WHERE `acronym` = 'SU';
UPDATE `buildings` SET `latitude` = 37.334067, `longitude` = -121.878512 WHERE `acronym` = 'DC';
UPDATE `buildings` SET `latitude` = 37.336825, `longitude` = -121.881132 WHERE `acronym` = 'ENG';
UPDATE `buildings` SET `latitude` = 37.336442, `longitude` = -121.878869, `photo_path` = 'boccardo_business.jpg' WHERE `acronym` = 'BBC';
UPDATE `buildings` SET `latitude` = 37.334148, `longitude` = -121.884354, `photo_path` = 'natural_science_building.jpg' WHERE `acronym` = 'SCI';
UPDATE `buildings` SET `latitude` = 37.334913, `longitude` = -121.881380 WHERE `acronym` = 'HB';
UPDATE `buildings` SET `latitude` = 37.334134, `longitude` = -121.882677 WHERE `acronym` = 'SPXC';
UPDATE `buildings` SET `latitude` = 37.339071, `longitude` = -121.881162 WHERE `acronym` = 'SSC';
UPDATE `buildings` SET `latitude` = 37.335926, `longitude` = -121.883344 WHERE `acronym` = 'CC';
