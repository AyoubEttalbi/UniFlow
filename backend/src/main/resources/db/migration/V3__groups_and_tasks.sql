-- ============================================================================
-- V3: Project groups, members, tasks, comments and project history
-- ============================================================================

CREATE TABLE project_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    school_id UUID NOT NULL REFERENCES schools(id) ON DELETE RESTRICT,
    activity_id UUID NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    invite_code VARCHAR(16) NOT NULL UNIQUE,
    invite_code_expires_at TIMESTAMPTZ,
    status VARCHAR(16) NOT NULL DEFAULT 'FORMING'
        CHECK (status IN ('FORMING', 'ACTIVE', 'SUBMITTED', 'ARCHIVED')),
    last_activity_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_project_groups_activity_name_ci
    ON project_groups (activity_id, lower(name));

CREATE INDEX ix_project_groups_school_activity ON project_groups (school_id, activity_id);
CREATE INDEX ix_project_groups_activity_status ON project_groups (activity_id, status);

CREATE TABLE group_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    activity_id UUID NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(8) NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('LEADER', 'MEMBER')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    left_at TIMESTAMPTZ,
    UNIQUE (group_id, student_id)
);

CREATE UNIQUE INDEX ux_group_one_active_leader
    ON group_members (group_id)
    WHERE role = 'LEADER' AND left_at IS NULL;

CREATE UNIQUE INDEX ux_group_one_active_member_per_activity
    ON group_members (activity_id, student_id)
    WHERE left_at IS NULL;

CREATE INDEX ix_group_members_student ON group_members (student_id) WHERE left_at IS NULL;

CREATE TABLE group_invite_redemptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    invite_code VARCHAR(16) NOT NULL,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    redeemed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (invite_code, student_id)
);

CREATE TABLE tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    assignee_member_id UUID REFERENCES group_members(id) ON DELETE SET NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'SUBMITTED', 'APPROVED')),
    progress_percent SMALLINT NOT NULL DEFAULT 0 CHECK (progress_percent BETWEEN 0 AND 100),
    weight NUMERIC(5,2) NOT NULL CHECK (weight > 0 AND weight <= 100),
    estimated_hours NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (estimated_hours >= 0),
    due_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    submitted_at TIMESTAMPTZ,
    approved_at TIMESTAMPTZ,
    is_milestone BOOLEAN NOT NULL DEFAULT FALSE,
    blocked_by_task_id UUID REFERENCES tasks(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_tasks_group_status ON tasks (group_id, status);
CREATE INDEX ix_tasks_group_due ON tasks (group_id, due_at);
CREATE INDEX ix_tasks_assignee ON tasks (assignee_member_id) WHERE assignee_member_id IS NOT NULL;

CREATE TABLE task_comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    parent_comment_id UUID REFERENCES task_comments(id) ON DELETE CASCADE,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    edited_at TIMESTAMPTZ,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX ix_task_comments_task_created ON task_comments (task_id, created_at) WHERE deleted_at IS NULL;

CREATE TABLE activity_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id UUID NOT NULL REFERENCES schools(id) ON DELETE RESTRICT,
    group_id UUID REFERENCES project_groups(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_activity_logs_group_created ON activity_logs (group_id, created_at DESC);
CREATE INDEX ix_activity_logs_school_created ON activity_logs (school_id, created_at DESC);
CREATE INDEX ix_activity_logs_actor_created ON activity_logs (actor_id, created_at DESC);

CREATE INDEX ix_tasks_assignee_status ON tasks (assignee_member_id, status)
    WHERE assignee_member_id IS NOT NULL;
CREATE INDEX ix_tasks_due_open ON tasks (due_at) WHERE status <> 'APPROVED';
CREATE INDEX ix_tasks_group_milestone ON tasks (group_id, is_milestone);
CREATE INDEX ix_tasks_blocked_by ON tasks (blocked_by_task_id) WHERE blocked_by_task_id IS NOT NULL;
CREATE INDEX ix_group_invite_redemptions_group ON group_invite_redemptions (group_id);
CREATE INDEX ix_task_comments_author ON task_comments (author_id);
CREATE INDEX ix_task_comments_parent ON task_comments (parent_comment_id) WHERE parent_comment_id IS NOT NULL;
CREATE INDEX ix_group_members_student_active ON group_members (student_id);
