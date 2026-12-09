USE studyfinder;

INSERT INTO users
(full_name, email, password_hash, email_verified, account_status)
VALUES
('Alex Li',
 'alex.li@sjsu.edu',
 'pbkdf2_sha256$600000$aXiJDwqqOtjwO6MxmJdiYQ==$1CcnRiFLFgWxcHSaF5KNdlFXpshQRPcEbq/cDzjgQEg=', -- LebronJames
 1,
 'active');

SET @user_id = LAST_INSERT_ID();

INSERT INTO students
(user_id, student_id)
VALUES
(@user_id, '002');

INSERT INTO users
(full_name, email, password_hash, email_verified, account_status)
VALUES
('Kyle Chen',
 'kyle.chen@sjsu.edu',
 'pbkdf2_sha256$600000$6bofLviJ2JxKhVspHVZKwg==$8TsbSHUe3mSXn6QgEpPGyB22HM3PD6vw7lbSh3rUJpw=', -- KyleKuzma
 1,
 'active');

SET @user_id = LAST_INSERT_ID();

INSERT INTO students
(user_id, student_id)
VALUES
(@user_id, '003');

INSERT INTO users
(full_name, email, password_hash, email_verified, account_status)
VALUES
('Jaylen Johnson',
 'jaylen.johnson@sjsu.edu',
 'pbkdf2_sha256$600000$tUyCNf/AaygK8vdqUanWpA==$Whv02uGOJ2I8xa+A9iUvOFisnoIC2y2FIfEdB+BxJ98=', -- JaylenBrown
 1,
 'active');

SET @user_id = LAST_INSERT_ID();

INSERT INTO students
(user_id, student_id)
VALUES
(@user_id, '004');


INSERT INTO users
(full_name, email, password_hash, email_verified, account_status)
VALUES
('Kobe Sanders',
 'kobe.sanders@sjsu.edu',
 'pbkdf2_sha256$600000$JuQo0htFGQHA8BMB+laBBQ==$N3XxKkAoZwvLrpzGdZk2xnEpXj0L6Admt4ER9dqGrYM=', -- KobeBryant
 1,
 'active');

SET @user_id = LAST_INSERT_ID();

INSERT INTO students
(user_id, student_id)
VALUES
(@user_id, '005');