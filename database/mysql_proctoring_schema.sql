CREATE DATABASE IF NOT EXISTS std1;
USE std1;

CREATE TABLE IF NOT EXISTS students (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    mobile_number VARCHAR(255),
    full_name VARCHAR(255),
    profile_pic_url VARCHAR(255),
    role VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS exam (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    duration_in_minutes INT NOT NULL
);

CREATE TABLE IF NOT EXISTS question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    text VARCHAR(1024) NOT NULL,
    option1 VARCHAR(255) NOT NULL,
    option2 VARCHAR(255) NOT NULL,
    option3 VARCHAR(255) NOT NULL,
    option4 VARCHAR(255) NOT NULL,
    correct_answer INT NOT NULL,
    marks INT NOT NULL,
    exam_id BIGINT NOT NULL,
    CONSTRAINT fk_question_exam FOREIGN KEY (exam_id) REFERENCES exam (id)
);

CREATE TABLE IF NOT EXISTS exam_results (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    exam_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    score_achieved INT NOT NULL DEFAULT 0,
    total_marks INT NOT NULL DEFAULT 0,
    auto_submitted BIT NOT NULL DEFAULT b'0',
    warning_count INT NOT NULL DEFAULT 0,
    started_at DATETIME,
    submission_time DATETIME,
    submitted_reason VARCHAR(255),
    CONSTRAINT fk_exam_result_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_exam_result_exam FOREIGN KEY (exam_id) REFERENCES exam (id)
);

CREATE TABLE IF NOT EXISTS exam_answers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_result_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option INT NOT NULL,
    CONSTRAINT fk_exam_answer_result FOREIGN KEY (exam_result_id) REFERENCES exam_results (id),
    CONSTRAINT fk_exam_answer_question FOREIGN KEY (question_id) REFERENCES question (id)
);

CREATE TABLE IF NOT EXISTS violations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    exam_id BIGINT NOT NULL,
    exam_result_id BIGINT NOT NULL,
    violation_type VARCHAR(40) NOT NULL,
    timestamp DATETIME NOT NULL,
    screenshot_path VARCHAR(255),
    warning_count INT NOT NULL,
    details VARCHAR(500),
    CONSTRAINT fk_violation_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_violation_exam FOREIGN KEY (exam_id) REFERENCES exam (id),
    CONSTRAINT fk_violation_result FOREIGN KEY (exam_result_id) REFERENCES exam_results (id)
);

CREATE TABLE IF NOT EXISTS screenshots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    exam_id BIGINT NOT NULL,
    exam_result_id BIGINT NOT NULL,
    violation_type VARCHAR(40),
    file_path VARCHAR(255) NOT NULL,
    captured_at DATETIME NOT NULL,
    CONSTRAINT fk_screenshot_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_screenshot_exam FOREIGN KEY (exam_id) REFERENCES exam (id),
    CONSTRAINT fk_screenshot_result FOREIGN KEY (exam_result_id) REFERENCES exam_results (id)
);

CREATE TABLE IF NOT EXISTS feedback_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_result_id BIGINT NOT NULL UNIQUE,
    total_warnings INT NOT NULL DEFAULT 0,
    face_not_visible_count INT NOT NULL DEFAULT 0,
    eyes_not_visible_count INT NOT NULL DEFAULT 0,
    multiple_faces_count INT NOT NULL DEFAULT 0,
    looking_away_count INT NOT NULL DEFAULT 0,
    tab_switch_count INT NOT NULL DEFAULT 0,
    window_blur_count INT NOT NULL DEFAULT 0,
    suspicious_movement_count INT NOT NULL DEFAULT 0,
    screenshots_captured INT NOT NULL DEFAULT 0,
    submitted_reason VARCHAR(255),
    performance_feedback_summary VARCHAR(800),
    CONSTRAINT fk_feedback_result FOREIGN KEY (exam_result_id) REFERENCES exam_results (id)
);
