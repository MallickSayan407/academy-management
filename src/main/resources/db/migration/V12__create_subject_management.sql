-- Reusable institution-wide subject catalogue.
CREATE TABLE `subjects` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `subject_code` VARCHAR(30) NOT NULL,
    `subject_name` VARCHAR(150) NOT NULL,
    `description` TEXT DEFAULT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'1',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_subject_code` (`subject_code`),
    KEY `idx_subjects_name` (`subject_name`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
-- A subject offering belongs to one academic group and has one assigned teacher.
CREATE TABLE `academic_group_subjects` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `academic_group_id` BIGINT NOT NULL,
    `subject_id` BIGINT NOT NULL,
    `teacher_id` BIGINT NOT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'1',
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_subject` (`academic_group_id`, `subject_id`),
    KEY `idx_group_subjects_subject` (`subject_id`),
    KEY `idx_group_subjects_teacher` (`teacher_id`),
    CONSTRAINT `fk_group_subjects_academic_group`
        FOREIGN KEY (`academic_group_id`)
        REFERENCES `academic_groups` (`id`),
    CONSTRAINT `fk_group_subjects_subject`
        FOREIGN KEY (`subject_id`)
        REFERENCES `subjects` (`id`),
    CONSTRAINT `fk_group_subjects_teacher`
        FOREIGN KEY (`teacher_id`)
        REFERENCES `teachers` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
-- Nullable for compatibility with any assignments created before V12.
-- New application-created assignments must reference a subject offering.
ALTER TABLE `assignments`
    ADD COLUMN `academic_group_subject_id` BIGINT DEFAULT NULL,
    ADD KEY `idx_assignments_group_subject` (`academic_group_subject_id`),
    ADD CONSTRAINT `fk_assignments_group_subject`
        FOREIGN KEY (`academic_group_subject_id`)
        REFERENCES `academic_group_subjects` (`id`);