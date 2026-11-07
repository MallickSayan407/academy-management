CREATE TABLE `assignments` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `academic_group_id` BIGINT NOT NULL,
    `teacher_id` BIGINT NOT NULL,
    `title` VARCHAR(200) NOT NULL,
    `description` TEXT DEFAULT NULL,
    `due_at` DATETIME(6) NOT NULL,
    `max_marks` DECIMAL(7,2) NOT NULL,
    CONSTRAINT `chk_assignment_max_marks`
        CHECK (`max_marks` > 0),
    `status` ENUM('DRAFT','PUBLISHED','CLOSED') NOT NULL DEFAULT 'DRAFT',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_assignments_group_status` (`academic_group_id`, `status`),
    KEY `idx_assignments_teacher_id` (`teacher_id`),
    KEY `idx_assignments_due_at` (`due_at`),
    CONSTRAINT `fk_assignments_academic_group`
        FOREIGN KEY (`academic_group_id`)
        REFERENCES `academic_groups` (`id`),
    CONSTRAINT `fk_assignments_teacher`
        FOREIGN KEY (`teacher_id`)
        REFERENCES `teachers` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `assignment_submissions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `assignment_id` BIGINT NOT NULL,
    `student_enrollment_id` BIGINT NOT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_assignment_submission_enrollment`
        (`assignment_id`, `student_enrollment_id`),
    KEY `idx_assignment_submissions_enrollment`
        (`student_enrollment_id`),
    CONSTRAINT `fk_assignment_submissions_assignment`
        FOREIGN KEY (`assignment_id`)
        REFERENCES `assignments` (`id`),
    CONSTRAINT `fk_assignment_submissions_enrollment`
        FOREIGN KEY (`student_enrollment_id`)
        REFERENCES `student_enrollments` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `assignment_submission_attempts` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `submission_id` BIGINT NOT NULL,
    `attempt_number` INT NOT NULL,
    CONSTRAINT `chk_assignment_attempt_number`
        CHECK (`attempt_number` > 0),
    `submitted_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `submission_text` LONGTEXT DEFAULT NULL,
    `attachment_reference` VARCHAR(1000) DEFAULT NULL,
    `status` ENUM('SUBMITTED','LATE','GRADED') NOT NULL,
    `marks_obtained` DECIMAL(7,2) DEFAULT NULL,
    CONSTRAINT `chk_assignment_marks_nonnegative`
        CHECK (`marks_obtained` IS NULL OR `marks_obtained` >= 0),
    `feedback` TEXT DEFAULT NULL,
    `graded_by_teacher_id` BIGINT DEFAULT NULL,
    `graded_at` DATETIME(6) DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_assignment_attempt_number`
        (`submission_id`, `attempt_number`),
    KEY `idx_assignment_attempts_submitted_at` (`submitted_at`),
    KEY `idx_assignment_attempts_graded_by` (`graded_by_teacher_id`),
    CONSTRAINT `fk_assignment_attempts_submission`
        FOREIGN KEY (`submission_id`)
        REFERENCES `assignment_submissions` (`id`),
    CONSTRAINT `fk_assignment_attempts_grading_teacher`
        FOREIGN KEY (`graded_by_teacher_id`)
        REFERENCES `teachers` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
