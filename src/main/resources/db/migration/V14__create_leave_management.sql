-- Create a separate leave-application workflow.
-- Attendance records remain manually managed by the class teacher.
CREATE TABLE `leave_requests` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `student_enrollment_id` BIGINT NOT NULL,
    `start_date` DATE NOT NULL,
    `end_date` DATE NOT NULL,
    `reason` VARCHAR(2000) NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    `reviewed_by` BIGINT NULL,
    `reviewed_at` DATETIME(6) NULL,
    `review_remarks` VARCHAR(1000) NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT `pk_leave_requests`
        PRIMARY KEY (`id`),
    CONSTRAINT `fk_leave_requests_enrollment`
        FOREIGN KEY (`student_enrollment_id`)
        REFERENCES `student_enrollments` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_leave_requests_reviewer`
        FOREIGN KEY (`reviewed_by`)
        REFERENCES `teachers` (`id`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,
    CONSTRAINT `chk_leave_request_dates`
        CHECK (`start_date` <= `end_date`),
    CONSTRAINT `chk_leave_request_status`
        CHECK (`status` IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT `chk_leave_rejected_requires_remarks` CHECK (`status` <> 'REJECTED' OR (`review_remarks` IS NOT NULL AND CHAR_LENGTH(TRIM(`review_remarks`)) > 0)),
    CONSTRAINT `chk_leave_request_review_state`
        CHECK (
            (`status` = 'PENDING'
                AND `reviewed_by` IS NULL
                AND `reviewed_at` IS NULL
                AND `review_remarks` IS NULL)
            OR
            (`status` = 'CANCELLED'
                AND `reviewed_by` IS NULL
                AND `reviewed_at` IS NULL
                AND `review_remarks` IS NULL)
            OR
            (`status` IN ('APPROVED', 'REJECTED')
                AND `reviewed_by` IS NOT NULL
                AND `reviewed_at` IS NOT NULL)
        ),
    INDEX `idx_leave_enrollment_status_dates`
        (`student_enrollment_id`, `status`, `start_date`, `end_date`),
    INDEX `idx_leave_reviewer` (`reviewed_by`),
    INDEX `idx_leave_created_at` (`created_at`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
