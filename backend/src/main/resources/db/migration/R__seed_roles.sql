-- Seed static roles
INSERT INTO roles (code, name) VALUES
    ('ADMIN', 'Administrator'),
    ('TEACHER', 'Teacher'),
    ('STUDENT', 'Student')
ON CONFLICT (code) DO NOTHING;
