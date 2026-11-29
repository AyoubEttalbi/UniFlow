CREATE TABLE materials (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    school_id uuid NOT NULL REFERENCES schools(id),
    module_id uuid NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    activity_id uuid REFERENCES activities(id),
    title varchar(200) NOT NULL,
    description text,
    type varchar(20) NOT NULL CHECK (type IN ('COURSE_PDF', 'TP', 'TD', 'EXAM_PAPER', 'CORRECTION', 'REFERENCE', 'OTHER')),
    visibility varchar(16) NOT NULL DEFAULT 'OFFICIAL' CHECK (visibility IN ('OFFICIAL', 'SHARED', 'PRIVATE')),
    status varchar(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PENDING_APPROVAL', 'PUBLISHED', 'ARCHIVED')),
    uploaded_by uuid NOT NULL REFERENCES users(id),
    approved_by uuid REFERENCES users(id),
    current_version_no integer NOT NULL DEFAULT 0,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE material_versions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    material_id uuid NOT NULL REFERENCES materials(id) ON DELETE CASCADE,
    version_no integer NOT NULL CHECK (version_no > 0),
    file_name varchar(255) NOT NULL,
    storage_key varchar(255) NOT NULL UNIQUE,
    content_type varchar(128) NOT NULL,
    size_bytes bigint NOT NULL CHECK (size_bytes > 0),
    checksum_sha256 varchar(64) NOT NULL,
    page_count integer CHECK (page_count > 0),
    notes text,
    created_by uuid NOT NULL REFERENCES users(id),
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (material_id, version_no)
);

CREATE TABLE material_chunks (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    material_version_id uuid NOT NULL REFERENCES material_versions(id) ON DELETE CASCADE,
    page_number integer NOT NULL CHECK (page_number > 0),
    ordinal integer NOT NULL CHECK (ordinal >= 0),
    content text NOT NULL,
    token_count integer NOT NULL DEFAULT 0 CHECK (token_count >= 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (material_version_id, ordinal)
);

CREATE TABLE generated_questions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    material_version_id uuid NOT NULL REFERENCES material_versions(id) ON DELETE CASCADE,
    module_id uuid NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    concept varchar(120) NOT NULL,
    type varchar(16) NOT NULL CHECK (type IN ('MCQ', 'TRUE_FALSE', 'SHORT_ANSWER', 'EXERCISE')),
    prompt text NOT NULL,
    payload jsonb NOT NULL,
    source_page integer CHECK (source_page > 0),
    status varchar(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_by uuid REFERENCES users(id),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX ix_materials_module_type_status ON materials (module_id, type, status);
CREATE INDEX ix_materials_uploaded_by ON materials (uploaded_by);
CREATE INDEX ix_material_versions_latest ON material_versions (material_id, version_no DESC);
CREATE INDEX ix_material_chunks_page ON material_chunks (material_version_id, page_number);
CREATE INDEX ix_generated_questions_review ON generated_questions (material_version_id, status);
