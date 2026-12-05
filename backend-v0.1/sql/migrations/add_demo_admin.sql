USE studyfinder;

-- A known admin login for demoing on any machine.
-- Email: demo.admin@sjsu.edu
-- Password: StudyFinderDemo1
-- Safe to re-run: INSERT IGNORE skips it if it already exists.

INSERT IGNORE INTO users (full_name, email, email_verified, password_hash, account_status, created_at) VALUES
('Demo Admin', 'demo.admin@sjsu.edu', 1,
 'pbkdf2_sha256$600000$NsWd0eG/Mbt7tjYPlk0K/Q==$EGbqiG+SfwIMgv1N6MfpZJZQABEsv0gv81oWLuVvhIA=',
 'active', NOW());

INSERT IGNORE INTO administrators (user_id, access_level)
SELECT user_id, 'super_admin' FROM users WHERE email = 'demo.admin@sjsu.edu';
