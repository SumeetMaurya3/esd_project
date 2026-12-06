-- alter_specialisation.sql : migrations and indexes (idempotent)
-- Migrate the old password-based employee table to the Google-login version
ALTER TABLE employee ADD COLUMN IF NOT EXISTS email VARCHAR(150);
ALTER TABLE employee ADD COLUMN IF NOT EXISTS name  VARCHAR(100);
DELETE FROM employee WHERE email IS NULL;
ALTER TABLE employee DROP COLUMN IF EXISTS password_hash;
ALTER TABLE employee DROP COLUMN IF EXISTS username;
ALTER TABLE employee ALTER COLUMN email SET NOT NULL;
ALTER TABLE employee ALTER COLUMN name  SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS employee_email_uk ON employee(email);

-- Indexes on foreign keys used by the specialisation query
CREATE INDEX IF NOT EXISTS idx_course_specialisation ON course(specialisation_id);
CREATE INDEX IF NOT EXISTS idx_specialisation_domain ON specialisation(domain_id);
CREATE INDEX IF NOT EXISTS idx_student_course_course ON student_course(course_id);
