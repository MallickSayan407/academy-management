-- Set the default maximum number of submission attempts to three.
-- Existing assignments automatically receive the default value.
ALTER TABLE `assignments`
    ADD COLUMN `max_attempts` INT NOT NULL DEFAULT 3,
    ADD CONSTRAINT `chk_assignment_max_attempts`
        CHECK (`max_attempts` > 0);
-- Preserve whether each submission attempt was submitted after the due date.
-- Existing attempts initially receive FALSE.
ALTER TABLE `assignment_submission_attempts`
    ADD COLUMN `submitted_late` BOOLEAN NOT NULL DEFAULT FALSE;
-- Backfill historical late submissions using timestamps.
-- This also identifies attempts that were late but subsequently graded.
UPDATE `assignment_submission_attempts` asa
INNER JOIN `assignment_submissions` s
    ON s.`id` = asa.`submission_id`
INNER JOIN `assignments` a
    ON a.`id` = s.`assignment_id`
SET asa.`submitted_late` = TRUE
WHERE asa.`submitted_at` > a.`due_at`;