-- Enforce at most one active academic session institution-wide.
ALTER TABLE `academic_sessions`
    ADD COLUMN `active_session_marker` TINYINT
        GENERATED ALWAYS AS (
            CASE WHEN `active` = b'1' THEN 1 ELSE NULL END
        ) STORED,
    ADD UNIQUE KEY `uk_one_active_academic_session`
        (`active_session_marker`);
-- Enforce at most one active semester within each academic session.
ALTER TABLE `semesters`
    ADD COLUMN `active_semester_marker` TINYINT
        GENERATED ALWAYS AS (
            CASE WHEN `active` = b'1' THEN 1 ELSE NULL END
        ) STORED,
    ADD UNIQUE KEY `uk_one_active_semester_per_session`
        (`academic_session_id`, `active_semester_marker`);