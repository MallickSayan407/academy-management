ALTER TABLE `student_enrollments`
    ADD UNIQUE KEY `uk_student_enrollments_id_student`
        (`id`, `student_id`);
ALTER TABLE `attendance`
    DROP FOREIGN KEY `fk_attendance_student_enrollment`,
    ADD CONSTRAINT `fk_attendance_enrollment_student`
        FOREIGN KEY (`student_enrollment_id`, `student_id`)
        REFERENCES `student_enrollments` (`id`, `student_id`);