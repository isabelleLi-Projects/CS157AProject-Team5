-- Demo polish: the original 10 sample reports (report_id 1-10) predate the wifi_quality
-- column, so they show "Unknown" on the Study Spot page. Fills in realistic values so the
-- Wi-Fi feature actually has something to show during a live demo. Safe to run more than
-- once; has no effect on any report an admin/student has since added.
USE studyfinder;

UPDATE reports SET wifi_quality = 'Strong' WHERE report_id = 1 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Strong' WHERE report_id = 2 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Weak'   WHERE report_id = 3 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Strong' WHERE report_id = 4 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Strong' WHERE report_id = 5 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Weak'   WHERE report_id = 6 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Strong' WHERE report_id = 7 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Weak'   WHERE report_id = 8 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'Strong' WHERE report_id = 9 AND wifi_quality IS NULL;
UPDATE reports SET wifi_quality = 'None'   WHERE report_id = 10 AND wifi_quality IS NULL;
