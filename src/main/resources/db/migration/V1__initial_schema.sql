CREATE TABLE `students` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `department` VARCHAR(255) DEFAULT NULL,
    `email` VARCHAR(255) NOT NULL,
    `name` VARCHAR(255) NOT NULL,
    `phone` VARCHAR(10) DEFAULT NULL,
    `student_year` INT DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `UKe2rndfrsx22acpq2ty1caeuyw` (`email`),
    UNIQUE KEY `uk_student_email` (`email`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `user_accounts` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `created_at` DATETIME(6) NOT NULL,
    `enabled` BIT(1) NOT NULL,
    `login_id` VARCHAR(50) NOT NULL,
    `password_hash` VARCHAR(100) NOT NULL,
    `role` ENUM('ADMIN','STUDENT','TEACHER') NOT NULL,
    `updated_at` DATETIME(6) NOT NULL,
    `student_id` BIGINT DEFAULT NULL,
    `password_change_required` BIT(1) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `UKpffekdvjpp64rkath1gjnjhmx` (`login_id`),
    UNIQUE KEY `uk_user_account_student` (`student_id`),
    CONSTRAINT `FKai6vsrp1aktadrurm6nqfoakh`
        FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `attendance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `attendance_date` DATE NOT NULL,
    `recorded_at` DATETIME(6) NOT NULL,
    `recorded_by` VARCHAR(100) NOT NULL,
    `remarks` VARCHAR(500) DEFAULT NULL,
    `status` ENUM('ABSENT','LATE','LEAVE','PRESENT') NOT NULL,
    `student_id` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_attendance_student_date`
        (`student_id`,`attendance_date`),
    KEY `idx_attendance_date` (`attendance_date`),
    CONSTRAINT `FK7121lveuhtmu9wa6m90ayd5yg`
        FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
