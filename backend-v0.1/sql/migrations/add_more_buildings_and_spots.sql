-- Run this if your database already has the original add_building_location_photo.sql applied
-- (new installs get all of this from schema.sql/sample_data.sql instead).
--
-- Replaces 8 of the 10 buildings' coordinates with the official ones read from SJSU's own
-- interactive map (the map.sjsu.edu / Concept3D "Atlas" API), and adds 5 more real campus
-- buildings plus one study spot in each, with sample reports/reviews following the same
-- pattern as the original 10. "Student Services Center" and "Computer Center" aren't listed
-- under any category we checked, so those two keep their Google Maps coordinates.
-- Safe to run more than once (every insert uses IGNORE).
USE studyfinder;

UPDATE `buildings` SET `latitude` = 37.335564, `longitude` = -121.885025 WHERE `acronym` = 'KING';
UPDATE `buildings` SET `latitude` = 37.336369, `longitude` = -121.881165 WHERE `acronym` = 'SU';
UPDATE `buildings` SET `latitude` = 37.334129, `longitude` = -121.878517 WHERE `acronym` = 'DC';
UPDATE `buildings` SET `latitude` = 37.337151, `longitude` = -121.881737 WHERE `acronym` = 'ENG';
UPDATE `buildings` SET `latitude` = 37.336731, `longitude` = -121.878723 WHERE `acronym` = 'BBC';
UPDATE `buildings` SET `latitude` = 37.334759, `longitude` = -121.884514 WHERE `acronym` = 'SCI';
UPDATE `buildings` SET `latitude` = 37.335773, `longitude` = -121.879158 WHERE `acronym` = 'HB';
UPDATE `buildings` SET `latitude` = 37.334167, `longitude` = -121.882523 WHERE `acronym` = 'SPXC';

INSERT IGNORE INTO `buildings` (`building_id`, `acronym`, `building_name`, `latitude`, `longitude`, `photo_path`) VALUES
(11,'TH','Tower Hall',37.335278,-121.883270,'tower_hall.jpg'),
(12,'BT','Business Tower',37.337173,-121.878929,NULL),
(13,'DBH','Dwight Bentel Hall',37.335075,-121.882553,NULL),
(14,'CCB','Central Classroom Building',37.335541,-121.881927,NULL),
(15,'CH','Clark Hall',37.336254,-121.882576,NULL);

INSERT IGNORE INTO `study_spots`
(`spot_id`, `building_id`, `spot_name`, `location_details`, `access_type`, `capacity`, `description`,
 `is_active`, `created_at`, `latitude`, `longitude`, `photo_path`) VALUES
(11,11,'Tower Hall Lobby Seating','Main lobby','Public access',30,'Historic lobby with tables near the entrance.',1,'2026-11-29 08:00:00',37.335278,-121.883270,'tower_hall.jpg'),
(12,12,'Business Tower Study Nook','Upper floor lounge','Student access',25,'Quiet seating with a view, between classes.',1,'2026-11-29 08:10:00',37.337173,-121.878929,NULL),
(13,13,'Dwight Bentel Hall Media Lounge','First floor lounge','Student access',20,'Small lounge near the journalism labs.',1,'2026-11-29 08:20:00',37.335075,-121.882553,NULL),
(14,14,'Central Classroom Study Nook','Hallway seating','Student access',20,'Seating between classes in the main hallway.',1,'2026-11-29 08:30:00',37.335541,-121.881927,NULL),
(15,15,'Clark Hall Quiet Corner','Second floor','Student access',20,'Quiet corner away from foot traffic.',1,'2026-11-29 08:40:00',37.336254,-121.882576,NULL);

INSERT IGNORE INTO `building_hours` (`building_id`, `day_of_week`, `opening_time`, `closing_time`) VALUES
(11,'Monday','07:00:00','22:00:00'),(11,'Tuesday','07:00:00','22:00:00'),(11,'Wednesday','07:00:00','22:00:00'),
(11,'Thursday','07:00:00','22:00:00'),(11,'Friday','07:00:00','22:00:00'),(11,'Saturday','08:00:00','18:00:00'),(11,'Sunday','08:00:00','18:00:00'),
(12,'Monday','07:00:00','22:00:00'),(12,'Tuesday','07:00:00','22:00:00'),(12,'Wednesday','07:00:00','22:00:00'),
(12,'Thursday','07:00:00','22:00:00'),(12,'Friday','07:00:00','22:00:00'),(12,'Saturday','08:00:00','18:00:00'),(12,'Sunday','08:00:00','18:00:00'),
(13,'Monday','07:00:00','22:00:00'),(13,'Tuesday','07:00:00','22:00:00'),(13,'Wednesday','07:00:00','22:00:00'),
(13,'Thursday','07:00:00','22:00:00'),(13,'Friday','07:00:00','22:00:00'),(13,'Saturday','08:00:00','18:00:00'),(13,'Sunday','08:00:00','18:00:00'),
(14,'Monday','07:00:00','22:00:00'),(14,'Tuesday','07:00:00','22:00:00'),(14,'Wednesday','07:00:00','22:00:00'),
(14,'Thursday','07:00:00','22:00:00'),(14,'Friday','07:00:00','22:00:00'),(14,'Saturday','08:00:00','18:00:00'),(14,'Sunday','08:00:00','18:00:00'),
(15,'Monday','07:00:00','22:00:00'),(15,'Tuesday','07:00:00','22:00:00'),(15,'Wednesday','07:00:00','22:00:00'),
(15,'Thursday','07:00:00','22:00:00'),(15,'Friday','07:00:00','22:00:00'),(15,'Saturday','08:00:00','18:00:00'),(15,'Sunday','08:00:00','18:00:00');

-- Same shape as reports before the wifi_quality column existed; if your database already has
-- that column (from add_rewards_face_value_photo.sql's sibling migration) it defaults to NULL
-- here, same as the original 10 sample reports did at first.
INSERT IGNORE INTO `reports`
(`report_id`, `user_id`, `spot_id`, `noise_level`, `crowdedness`, `outlets_available`, `smell_level`, `notes`, `created_at`, `distance_from_spot`) VALUES
(11,1,11,'Moderate','Available',1,'None','Nice spot to sit between classes.','2026-11-29 09:00:00',4.00),
(12,2,12,'Quiet','Available',1,'None','Good view and not many people around.','2026-11-29 09:10:00',6.50),
(13,3,13,'Quiet','Available',0,'None','Small but usually free.','2026-11-29 09:20:00',3.00),
(14,4,14,'Moderate','Crowded',1,'None','Gets busy right before classes start.','2026-11-29 09:30:00',5.00),
(15,5,15,'Quiet','Available',1,'None','Out of the way and quiet.','2026-11-29 09:40:00',2.50);

INSERT IGNORE INTO `reviews` (`review_id`, `user_id`, `spot_id`, `rating`, `review_text`, `created_at`, `is_visible`) VALUES
(11,6,11,NULL,'Love the historic building, good light.','2026-11-29 09:30:00',1),
(12,7,12,NULL,'Underrated spot, rarely crowded.','2026-11-29 09:40:00',1),
(13,8,13,NULL,'Convenient for journalism students.','2026-11-29 09:50:00',1),
(14,9,14,NULL,'Fine for a quick study session.','2026-11-29 10:00:00',1),
(15,10,15,NULL,'My favorite quiet spot on campus.','2026-11-29 10:10:00',1);
