-- Staff face enrollment and staff attendance.
-- This module is separate from student attendance.
-- Eligible accounts: ADMIN and TEACHER only.
-- Spring Boot owns authorization, encryption, verification workflow and attendance writes.
CREATE TABLE `staff_face_profiles` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_account_id` BIGINT NOT NULL,
    `encrypted_embedding` BLOB NOT NULL,
    `active` BIT(1) NOT NULL DEFAULT b'1',
    `enrolled_at` DATETIME(6) NOT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_staff_face_profile_user` (`user_account_id`),
    CONSTRAINT `fk_staff_face_profile_user`
        FOREIGN KEY (`user_account_id`)
        REFERENCES `user_accounts` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `staff_attendance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_account_id` BIGINT NOT NULL,
    `attendance_date` DATE NOT NULL,
    `check_in_at` DATETIME(6) NOT NULL,
    `check_out_at` DATETIME(6) DEFAULT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_staff_attendance_user_date`
        (`user_account_id`, `attendance_date`),
    KEY `idx_staff_attendance_date` (`attendance_date`),
    CONSTRAINT `fk_staff_attendance_user`
        FOREIGN KEY (`user_account_id`)
        REFERENCES `user_accounts` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,
    CONSTRAINT `chk_staff_attendance_checkout`
        CHECK (
            `check_out_at` IS NULL
            OR `check_out_at` >= `check_in_at`
        )
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;