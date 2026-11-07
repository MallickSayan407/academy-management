CREATE TABLE `student_academic_progressions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `student_enrollment_id` BIGINT NOT NULL,
    `result` ENUM('PROMOTED','FAILED','REPEAT') NOT NULL,
    `result_date` DATE DEFAULT NULL,
    `remarks` VARCHAR(1000) DEFAULT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_academic_progression_enrollment`
        (`student_enrollment_id`),
    KEY `idx_academic_progression_result` (`result`),
    CONSTRAINT `fk_academic_progression_enrollment`
        FOREIGN KEY (`student_enrollment_id`)
        REFERENCES `student_enrollments` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
