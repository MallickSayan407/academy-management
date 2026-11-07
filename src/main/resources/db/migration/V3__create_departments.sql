CREATE TABLE `departments` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `department_code` VARCHAR(255) NOT NULL,
    `department_name` VARCHAR(150) DEFAULT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_department_code` (`department_code`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO `departments` (`department_code`)
SELECT DISTINCT TRIM(`department`)
FROM (
    SELECT `department`
    FROM `students`
    WHERE `department` IS NOT NULL
      AND TRIM(`department`) <> ''
    UNION
    SELECT `department`
    FROM `teachers`
    WHERE `department` IS NOT NULL
      AND TRIM(`department`) <> ''
) AS existing_departments;
ALTER TABLE `students`
    ADD COLUMN `department_id` BIGINT DEFAULT NULL;
ALTER TABLE `students`
    ADD KEY `idx_students_department_id` (`department_id`);
ALTER TABLE `students`
    ADD CONSTRAINT `fk_students_department`
        FOREIGN KEY (`department_id`)
        REFERENCES `departments` (`id`);
UPDATE `students` s
JOIN `departments` d
    ON d.`department_code` = TRIM(s.`department`)
SET s.`department_id` = d.`id`
WHERE s.`department` IS NOT NULL
  AND TRIM(s.`department`) <> '';
ALTER TABLE `teachers`
    ADD COLUMN `department_id` BIGINT DEFAULT NULL;
ALTER TABLE `teachers`
    ADD KEY `idx_teachers_department_id` (`department_id`);
ALTER TABLE `teachers`
    ADD CONSTRAINT `fk_teachers_department`
        FOREIGN KEY (`department_id`)
        REFERENCES `departments` (`id`);
UPDATE `teachers` t
JOIN `departments` d
    ON d.`department_code` = TRIM(t.`department`)
SET t.`department_id` = d.`id`
WHERE t.`department` IS NOT NULL
  AND TRIM(t.`department`) <> '';
