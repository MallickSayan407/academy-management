CREATE TABLE `student_enrollments` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `student_id` BIGINT NOT NULL,
    `academic_group_id` BIGINT NOT NULL,
    `enrollment_date` DATE NOT NULL,
    `status` ENUM('ACTIVE','COMPLETED','WITHDRAWN') NOT NULL,
    `active_student_id` BIGINT
        GENERATED ALWAYS AS (
            CASE
                WHEN `status` = 'ACTIVE' THEN `student_id`
                ELSE NULL
            END
        ) STORED,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_student_enrollment_active_student`
        (`active_student_id`),
    KEY `idx_student_enrollments_student_id` (`student_id`),
    KEY `idx_student_enrollments_group_status`
        (`academic_group_id`, `status`),
    CONSTRAINT `fk_student_enrollments_student`
        FOREIGN KEY (`student_id`)
        REFERENCES `students` (`id`),
    CONSTRAINT `fk_student_enrollments_academic_group`
        FOREIGN KEY (`academic_group_id`)
        REFERENCES `academic_groups` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
