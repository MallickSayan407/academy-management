ALTER TABLE `attendance`
    ADD COLUMN `student_enrollment_id` BIGINT DEFAULT NULL;

ALTER TABLE `attendance`
    ADD UNIQUE KEY `uk_attendance_enrollment_date`
        (`student_enrollment_id`, `attendance_date`);
ALTER TABLE `attendance`
    ADD CONSTRAINT `fk_attendance_student_enrollment`
        FOREIGN KEY (`student_enrollment_id`)
        REFERENCES `student_enrollments` (`id`);
