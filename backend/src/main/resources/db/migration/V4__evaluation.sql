-- ============================================================================
-- V4: Submissions, versions, evaluations, grades and peer reviews
-- ============================================================================

CREATE TABLE task_submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id UUID NOT NULL UNIQUE REFERENCES tasks(id) ON DELETE CASCADE,
    submitted_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'CHANGES_REQUESTED', 'RESUBMITTED', 'APPROVED')),
    current_version_no INTEGER NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ,
    reviewed_by UUID REFERENCES users(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_task_submissions_status ON task_submissions (status, submitted_at DESC);
CREATE INDEX ix_task_submissions_reviewer ON task_submissions (reviewed_by, status) WHERE reviewed_by IS NOT NULL;

CREATE TABLE submission_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id UUID NOT NULL REFERENCES task_submissions(id) ON DELETE CASCADE,
    version_no INTEGER NOT NULL CHECK (version_no > 0),
    file_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(128) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
    checksum_sha256 VARCHAR(64) NOT NULL,
    notes TEXT,
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (submission_id, version_no)
);

CREATE INDEX ix_submission_versions_submission ON submission_versions (submission_id, version_no DESC);

CREATE TABLE evaluations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id UUID REFERENCES task_submissions(id) ON DELETE CASCADE,
    group_id UUID REFERENCES project_groups(id) ON DELETE CASCADE,
    member_id UUID REFERENCES group_members(id) ON DELETE CASCADE,
    evaluator_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    score NUMERIC(5,2) CHECK (score >= 0),
    max_score NUMERIC(5,2) NOT NULL DEFAULT 100 CHECK (max_score > 0),
    feedback TEXT,
    evaluated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (submission_id IS NOT NULL OR group_id IS NOT NULL OR member_id IS NOT NULL)
);

CREATE INDEX ix_evaluations_submission ON evaluations (submission_id, evaluated_at) WHERE submission_id IS NOT NULL;
CREATE INDEX ix_evaluations_group ON evaluations (group_id, evaluated_at DESC) WHERE group_id IS NOT NULL;
CREATE INDEX ix_evaluations_member ON evaluations (member_id, evaluated_at DESC) WHERE member_id IS NOT NULL;

CREATE TABLE grades (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    module_id UUID NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_id UUID REFERENCES activities(id) ON DELETE CASCADE,
    score NUMERIC(5,2) NOT NULL CHECK (score >= 0),
    max_score NUMERIC(5,2) NOT NULL DEFAULT 20 CHECK (max_score > 0),
    source VARCHAR(16) NOT NULL DEFAULT 'TEACHER'
        CHECK (source IN ('TEACHER', 'PEER', 'SYSTEM')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_grades_activity ON grades (module_id, student_id, activity_id)
    WHERE activity_id IS NOT NULL;
CREATE UNIQUE INDEX ux_grades_module ON grades (module_id, student_id)
    WHERE activity_id IS NULL;
CREATE INDEX ix_grades_student ON grades (student_id, published_at DESC);
CREATE INDEX ix_grades_module_created ON grades (module_id, created_at DESC);

CREATE TABLE peer_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    reviewer_member_id UUID NOT NULL REFERENCES group_members(id) ON DELETE CASCADE,
    reviewee_member_id UUID NOT NULL REFERENCES group_members(id) ON DELETE CASCADE,
    task_id UUID REFERENCES tasks(id) ON DELETE CASCADE,
    score NUMERIC(5,2) NOT NULL CHECK (score >= 0 AND score <= 100),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (group_id, reviewer_member_id, reviewee_member_id),
    CHECK (reviewer_member_id <> reviewee_member_id)
);

CREATE INDEX ix_peer_reviews_group ON peer_reviews (group_id);
CREATE INDEX ix_peer_reviews_reviewee ON peer_reviews (reviewee_member_id);
