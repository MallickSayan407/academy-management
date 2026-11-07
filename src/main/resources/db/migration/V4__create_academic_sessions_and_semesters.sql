CREATE TABLE `academic_sessions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `session_name` VARCHAR(20) NOT NULL,
    `start_date` DATE NOT NULL,
    `end_date` DATE NOT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_academic_session_name` (`session_name`),
    CONSTRAINT `chk_academic_session_dates`
        CHECK (`end_date` > `start_date`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `semesters` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `academic_session_id` BIGINT NOT NULL,
    `semester_number` INT NOT NULL,
    `semester_name` VARCHAR(50) NOT NULL,
    `start_date` DATE NOT NULL,
    `end_date` DATE NOT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_semester_session_number`
        (`academic_session_id`, `semester_number`),
    CONSTRAINT `chk_semester_number`
        CHECK (`semester_number` > 0),
    CONSTRAINT `chk_semester_dates`
        CHECK (`end_date` > `start_date`),
    CONSTRAINT `fk_semesters_academic_session`
        FOREIGN KEY (`academic_session_id`)
        REFERENCES `academic_sessions` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
