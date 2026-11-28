-- ============================================================================
-- V2: Activities, planner, attachments, completions, notifications
-- ============================================================================

CREATE TABLE activities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    school_id UUID NOT NULL REFERENCES schools(id) ON DELETE RESTRICT,
    module_id UUID NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    type VARCHAR(16) NOT NULL CHECK (type IN ('COURSE', 'TD', 'TP', 'PROJECT', 'EXAM')),
    title VARCHAR(200) NOT NULL,
    description TEXT,
    starts_at TIMESTAMPTZ,
    due_at TIMESTAMPTZ,
    estimated_hours NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (estimated_hours >= 0),
    weight NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (weight >= 0 AND weight <= 100),
    manual_priority SMALLINT CHECK (manual_priority BETWEEN 1 AND 5),
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED')),
    allow_student_groups BOOLEAN NOT NULL DEFAULT TRUE,
    max_group_size SMALLINT CHECK (max_group_size > 0),
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (starts_at IS NULL OR due_at IS NULL OR starts_at <= due_at)
);

CREATE INDEX ix_activities_school_id ON activities (school_id);
CREATE INDEX ix_activities_module_id ON activities (module_id);
CREATE INDEX ix_activities_module_due_published ON activities (module_id, due_at) WHERE status = 'PUBLISHED';
CREATE INDEX ix_activities_due_published ON activities (due_at) WHERE status = 'PUBLISHED';

CREATE TABLE activity_attachments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    activity_id UUID NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(128) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
    checksum_sha256 VARCHAR(64) NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_activity_attachments_activity ON activity_attachments (activity_id);

CREATE TABLE activity_completions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    activity_id UUID NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(16) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    remaining_hours NUMERIC(5,2) CHECK (remaining_hours >= 0),
    completed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (activity_id, student_id)
);

CREATE INDEX ix_activity_completions_student ON activity_completions (student_id);

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    school_id UUID NOT NULL REFERENCES schools(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    payload JSONB,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ
);

CREATE INDEX ix_notifications_user_created ON notifications (user_id, created_at DESC);
CREATE INDEX ix_notifications_user_unread ON notifications (user_id) WHERE read_at IS NULL;
CREATE INDEX ix_notifications_school_user ON notifications (school_id, user_id);
