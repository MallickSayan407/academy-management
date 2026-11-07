CREATE TABLE `teachers` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `email` VARCHAR(150) NOT NULL,
    `phone` VARCHAR(10) DEFAULT NULL,
    `subject` VARCHAR(100) NOT NULL,
    `qualification` VARCHAR(150) DEFAULT NULL,
    `joining_date` DATE DEFAULT NULL,
    `department` VARCHAR(100) NOT NULL,
    `active` BIT(1) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_teacher_email` (`email`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
ALTER TABLE `user_accounts`
    ADD COLUMN `teacher_id` BIGINT DEFAULT NULL;
ALTER TABLE `user_accounts`
    ADD CONSTRAINT `uk_user_account_teacher`
        UNIQUE (`teacher_id`);
ALTER TABLE `user_accounts`
    ADD CONSTRAINT `fk_user_account_teacher`
        FOREIGN KEY (`teacher_id`) REFERENCES `teachers` (`id`);
