-- A singleton row used to serialize academic session and semester
-- activation/deactivation operations across application instances.
CREATE TABLE `academic_activation_lock` (
    `id` TINYINT NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `chk_academic_activation_lock_singleton`
        CHECK (`id` = 1)
) ENGINE=InnoDB;
-- The application must lock this row before changing activation state.
INSERT INTO `academic_activation_lock` (`id`)
VALUES (1);