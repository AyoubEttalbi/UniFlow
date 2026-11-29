CREATE TABLE quizzes (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    school_id uuid NOT NULL REFERENCES schools(id),
    module_id uuid NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    material_version_id uuid REFERENCES material_versions(id),
    activity_id uuid REFERENCES activities(id),
    title varchar(200) NOT NULL,
    description text,
    difficulty varchar(8) NOT NULL DEFAULT 'MEDIUM' CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    generated_by varchar(8) NOT NULL DEFAULT 'AI' CHECK (generated_by IN ('AI', 'TEACHER', 'STUDENT')),
    status varchar(16) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    time_limit_minutes integer CHECK (time_limit_minutes > 0),
    created_by uuid NOT NULL REFERENCES users(id),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE questions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    quiz_id uuid NOT NULL REFERENCES quizzes(id) ON DELETE CASCADE,
    type varchar(16) NOT NULL CHECK (type IN ('MCQ', 'TRUE_FALSE', 'SHORT_ANSWER', 'EXERCISE')),
    prompt text NOT NULL,
    options jsonb,
    correct_answer jsonb NOT NULL,
    explanation text,
    concept varchar(120) NOT NULL,
    points numeric(4,2) NOT NULL DEFAULT 1 CHECK (points > 0),
    source_material_version_id uuid REFERENCES material_versions(id),
    source_page integer CHECK (source_page > 0),
    position integer NOT NULL DEFAULT 0,
    UNIQUE (quiz_id, position)
);

CREATE TABLE quiz_attempts (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    quiz_id uuid NOT NULL REFERENCES quizzes(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES users(id),
    status varchar(16) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'ABANDONED')),
    started_at timestamptz NOT NULL DEFAULT now(),
    submitted_at timestamptz,
    score numeric(5,2),
    max_score numeric(5,2),
    duration_seconds integer CHECK (duration_seconds >= 0)
);

CREATE TABLE answers (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    attempt_id uuid NOT NULL REFERENCES quiz_attempts(id) ON DELETE CASCADE,
    question_id uuid NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    response jsonb,
    is_correct boolean,
    points_awarded numeric(4,2) CHECK (points_awarded >= 0),
    feedback text,
    answered_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (attempt_id, question_id)
);

CREATE TABLE concept_mastery (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    module_id uuid NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    concept varchar(120) NOT NULL,
    mastery numeric(5,2) NOT NULL DEFAULT 0 CHECK (mastery >= 0 AND mastery <= 100),
    attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    correct_answers integer NOT NULL DEFAULT 0 CHECK (correct_answers >= 0),
    last_evaluated_at timestamptz,
    UNIQUE (student_id, module_id, concept)
);

CREATE TABLE review_cards (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    module_id uuid NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    source_type varchar(12) NOT NULL CHECK (source_type IN ('QUESTION', 'FLASHCARD')),
    source_id uuid NOT NULL,
    concept varchar(120) NOT NULL,
    ease_factor numeric(4,2) NOT NULL DEFAULT 2.50 CHECK (ease_factor >= 1.30),
    interval_days integer NOT NULL DEFAULT 0 CHECK (interval_days >= 0),
    repetitions integer NOT NULL DEFAULT 0 CHECK (repetitions >= 0),
    lapses integer NOT NULL DEFAULT 0 CHECK (lapses >= 0),
    due_at timestamptz NOT NULL,
    last_reviewed_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (student_id, source_type, source_id)
);

CREATE TABLE study_sessions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    module_id uuid NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
    activity_type varchar(16) NOT NULL CHECK (activity_type IN ('QUIZ', 'FLASHCARD', 'READING', 'EXERCISE', 'OTHER')),
    source_id uuid,
    started_at timestamptz NOT NULL,
    ended_at timestamptz,
    minutes integer NOT NULL DEFAULT 0 CHECK (minutes >= 0)
);

CREATE INDEX ix_quizzes_module_status ON quizzes (module_id, status);
CREATE INDEX ix_questions_concept ON questions (concept);
CREATE INDEX ix_quiz_attempts_student ON quiz_attempts (student_id, started_at DESC);
CREATE INDEX ix_quiz_attempts_quiz ON quiz_attempts (quiz_id);
CREATE INDEX ix_answers_attempt_question ON answers (attempt_id, question_id);
CREATE INDEX ix_concept_mastery_student_module ON concept_mastery (student_id, module_id);
CREATE INDEX ix_review_cards_due ON review_cards (student_id, due_at);
CREATE INDEX ix_study_sessions_student ON study_sessions (student_id, started_at DESC);
CREATE INDEX ix_study_sessions_module ON study_sessions (module_id);
