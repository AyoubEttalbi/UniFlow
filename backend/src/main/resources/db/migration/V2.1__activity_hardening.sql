-- ============================================================================
-- V2.1: Concurrency control, notification provenance and missing indexes
-- ============================================================================

ALTER TABLE activities ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE activity_completions ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE notifications ADD COLUMN activity_id UUID REFERENCES activities(id) ON DELETE CASCADE;

CREATE UNIQUE INDEX ux_notifications_activity_user_type
    ON notifications (activity_id, user_id, type)
    WHERE activity_id IS NOT NULL;

CREATE INDEX ix_activity_completions_student_status
    ON activity_completions (student_id, status);

CREATE INDEX ix_notifications_user_read_created
    ON notifications (user_id, read_at, created_at DESC);
