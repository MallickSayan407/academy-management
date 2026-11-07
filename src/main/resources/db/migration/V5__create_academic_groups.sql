CREATE TABLE `academic_groups` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `department_id` BIGINT NOT NULL,
    `semester_id` BIGINT NOT NULL,
    `class_teacher_id` BIGINT DEFAULT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_academic_group_department_semester`
        (`department_id`, `semester_id`),
    UNIQUE KEY `uk_academic_group_class_teacher`
        (`class_teacher_id`),
    KEY `idx_academic_groups_semester_id` (`semester_id`),
    CONSTRAINT `fk_academic_groups_department`
        FOREIGN KEY (`department_id`)
        REFERENCES `departments` (`id`),
    CONSTRAINT `fk_academic_groups_semester`
        FOREIGN KEY (`semester_id`)
        REFERENCES `semesters` (`id`),
    CONSTRAINT `fk_academic_groups_class_teacher`
        FOREIGN KEY (`class_teacher_id`)
        REFERENCES `teachers` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
