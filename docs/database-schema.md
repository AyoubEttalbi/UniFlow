# UniFlow — Database Schema Design

**Engine:** PostgreSQL 16 · **Migrations:** Flyway · **Access:** Spring Data JPA
**Status:** target schema; migrations V1, V2, V2.1, V3, V4, V5, V6 and V7 implement all 37 tables · **Last updated:** 2026-11-29

---

## 1. Design goals

| Goal | Decision |
| --- | --- |
| Multi-school from day one | `school_id` on every tenant-owned table, even though the pilot runs one school |
| Stable public identifiers | UUID primary keys for domain tables; `bigint` identity only for high-volume append-only logs |
| Safe concurrent group edits | `version bigint` optimistic locking on group-scoped mutable aggregates (`project_groups`, `tasks`, `task_submissions`, `materials`) |
| Auditability | `activity_logs` (project history, user-visible) separated from `audit_logs` (security/admin, append-only) |
| Evolvable enums | `varchar` + `CHECK` constraints instead of native PostgreSQL enums, so values can be added with a normal migration |
| Predictable timestamps | `timestamptz` everywhere, stored in UTC; the UI renders in the school timezone |
| Fast dashboards | Query-driven composite and partial indexes; no N+1; read projections for teacher/analytics views |
| Weighted progress and contribution | Weights and effort live on `tasks`; derived values are computed in the service layer, not stored as truth |

**Not in scope for V1:** table partitioning, row-level security, full-text search indexes, soft deletes on every table. Each is noted where it would be added later.

---

## 2. Conventions

- **Naming:** `snake_case`, plural table names, singular column names, `_id` suffix for foreign keys.
- **PK:** `id uuid PRIMARY KEY DEFAULT gen_random_uuid()` (built into PostgreSQL 13+).
- **FK:** `REFERENCES ... ON DELETE RESTRICT` by default; `ON DELETE CASCADE` only for owned children (versions, answers, attachments, comments).
- **Timestamps:** `created_at timestamptz NOT NULL DEFAULT now()`, `updated_at timestamptz NOT NULL DEFAULT now()` maintained by JPA (`@CreationTimestamp`, `@UpdateTimestamp`).
- **Money-like decimals:** `numeric(p,s)`, never `float`, for weights, hours, scores and ease factors.
- **Enums:** `varchar` + named `CHECK` constraint, mapped with `@Enumerated(EnumType.STRING)`.
- **Booleans:** `NOT NULL DEFAULT false` unless tri-state is genuinely needed.
- **Text:** `text` for free-form content, `varchar(n)` only where a hard UI limit exists.
- **Email:** `varchar(255)` with a unique index on `lower(email)`; no `citext` extension dependency.
- **Tenancy:** `school_id` is denormalized onto child tables that are queried directly by school (activities, groups, materials, quizzes, notifications, logs).
- **JSONB:** only for genuinely schemaless payloads (notification payload, quiz options, AI metadata). Anything filtered or joined gets a real column.

---

## 3. Entity-relationship overview

### 3.1 Identity and academic structure

```mermaid
erDiagram
    SCHOOLS ||--o{ USERS : "employs / enrolls"
    SCHOOLS ||--o{ ACADEMIC_YEARS : "runs"
    ACADEMIC_YEARS ||--o{ SEMESTERS : "contains"
    SEMESTERS ||--o{ MODULES : "contains"
    USERS ||--o{ MODULES : "teaches"
    MODULES ||--o{ ENROLLMENTS : "has"
    USERS ||--o{ ENROLLMENTS : "enrolls in"
    MODULES ||--o{ ACTIVITIES : "contains"
    ACTIVITIES ||--o{ ACTIVITY_ATTACHMENTS : "has"
    ACTIVITIES ||--o{ ACTIVITY_COMPLETIONS : "tracks"
    USERS ||--o{ ACTIVITY_COMPLETIONS : "completes"
    USERS ||--o{ USER_ROLES : "is granted"
    ROLES ||--o{ USER_ROLES : "grants"
    USERS ||--o{ REFRESH_TOKENS : "holds"
```

### 3.2 Groups, tasks, submissions, evaluation

```mermaid
erDiagram
    ACTIVITIES ||--o{ PROJECT_GROUPS : "instantiates"
    PROJECT_GROUPS ||--o{ GROUP_MEMBERS : "has"
    USERS ||--o{ GROUP_MEMBERS : "joins"
    PROJECT_GROUPS ||--o{ TASKS : "contains"
    GROUP_MEMBERS ||--o{ TASKS : "is assigned"
    TASKS ||--o{ TASK_COMMENTS : "discusses"
    TASKS ||--o| TASK_SUBMISSIONS : "is delivered through"
    TASK_SUBMISSIONS ||--o{ SUBMISSION_VERSIONS : "keeps"
    TASK_SUBMISSIONS ||--o{ EVALUATIONS : "receives"
    PROJECT_GROUPS ||--o{ PEER_REVIEWS : "collects"
    MODULES ||--o{ GRADES : "produces"
    ACTIVITIES ||--o{ GRADES : "scopes"
```

### 3.3 Learning, resources, exam preparation

```mermaid
erDiagram
    MODULES ||--o{ MATERIALS : "owns"
    MATERIALS ||--o{ MATERIAL_VERSIONS : "versions"
    MATERIAL_VERSIONS ||--o{ MATERIAL_CHUNKS : "is split into"
    MATERIAL_VERSIONS ||--o{ GENERATED_QUESTIONS : "yields"
    MODULES ||--o{ QUIZZES : "has"
    MATERIAL_VERSIONS ||--o{ QUIZZES : "sources"
    QUIZZES ||--o{ QUESTIONS : "contains"
    QUIZZES ||--o{ QUIZ_ATTEMPTS : "is attempted"
    QUIZ_ATTEMPTS ||--o{ ANSWERS : "records"
    QUESTIONS ||--o{ ANSWERS : "is answered"
    MODULES ||--o{ CONCEPT_MASTERY : "tracks"
    MODULES ||--o{ REVIEW_CARDS : "schedules"
    MODULES ||--o{ STUDY_SESSIONS : "logs"
```

### 3.4 Notifications, history, audit

```mermaid
erDiagram
    USERS ||--|| NOTIFICATION_PREFERENCES : "configures"
    USERS ||--o{ NOTIFICATIONS : "receives"
    PROJECT_GROUPS ||--o{ ACTIVITY_LOGS : "records"
    USERS ||--o{ ACTIVITY_LOGS : "acts"
    USERS ||--o{ AUDIT_LOGS : "triggers"
```

---

## 4. Table catalog

### 4.1 Identity and access

#### `schools`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `code` | `varchar(32)` | `NOT NULL`, unique |
| `name` | `varchar(160)` | `NOT NULL` |
| `timezone` | `varchar(64)` | `NOT NULL DEFAULT 'UTC'` (IANA name) |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `users`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `email` | `varchar(255)` | `NOT NULL`; unique index on `lower(email)` |
| `password_hash` | `varchar(255)` | `NOT NULL` (BCrypt cost 12) |
| `first_name`, `last_name` | `varchar(80)` | `NOT NULL` |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'ACTIVE'`, check in `ACTIVE`, `INACTIVE`, `SUSPENDED` |
| `locale` | `varchar(16)` | `NOT NULL DEFAULT 'en'` |
| `last_login_at` | `timestamptz` | nullable |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

`user_roles` is the authorization source of truth; a user can technically hold several roles, but the pilot UI assigns one.

#### `roles`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `smallint` | PK, generated always as identity |
| `code` | `varchar(16)` | `NOT NULL`, unique, check in `ADMIN`, `TEACHER`, `STUDENT` |
| `name` | `varchar(60)` | `NOT NULL` |

Seeded rows: `ADMIN`, `TEACHER`, `STUDENT`.

#### `user_roles`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `user_id` | `uuid` | FK → `users`, `ON DELETE CASCADE` |
| `role_id` | `smallint` | FK → `roles` |
| `granted_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| PK | | `(user_id, role_id)` |

#### `refresh_tokens`

Not in the original table list; required for rotating JWT refresh tokens.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `user_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `family_id` | `uuid` | `NOT NULL` (shared across a rotation chain for fast family revocation) |
| `token_hash` | `varchar(64)` | `NOT NULL`, unique (SHA-256 of the opaque token) |
| `expires_at` | `timestamptz` | `NOT NULL` |
| `revoked_at` | `timestamptz` | nullable |
| `replaced_by_id` | `uuid` | nullable FK → `refresh_tokens` (rotation chain) |
| `user_agent` | `varchar(255)` | nullable |
| `ip` | `inet` | nullable |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` |

### 4.2 Academic structure

#### `academic_years`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `label` | `varchar(20)` | `NOT NULL`, e.g. `2026-2027`; unique `(school_id, label)` |
| `starts_on`, `ends_on` | `date` | `NOT NULL`, check `ends_on > starts_on` |
| `is_current` | `boolean` | `NOT NULL DEFAULT false`; one current year per school enforced in service |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `semesters`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `academic_year_id` | `uuid` | `NOT NULL` FK → `academic_years`, `ON DELETE CASCADE` |
| `number` | `smallint` | `NOT NULL`, check 1–6; unique `(academic_year_id, number)` |
| `starts_on`, `ends_on` | `date` | `NOT NULL`, check `ends_on > starts_on` |
| `is_current` | `boolean` | `NOT NULL DEFAULT false` |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `modules`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `semester_id` | `uuid` | `NOT NULL` FK → `semesters` |
| `code` | `varchar(32)` | `NOT NULL`, e.g. `JAVA-ADV`; unique `(semester_id, code)` |
| `name` | `varchar(160)` | `NOT NULL` |
| `description` | `text` | nullable |
| `credits` | `smallint` | `NOT NULL DEFAULT 0`, check 0–30 |
| `teacher_id` | `uuid` | `NOT NULL` FK → `users` (role `TEACHER` enforced in service) |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'ACTIVE'`, check in `DRAFT`, `ACTIVE`, `ARCHIVED` |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `enrollments`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `student_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'ACTIVE'`, check in `ACTIVE`, `DROPPED`, `COMPLETED` |
| `enrolled_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| `dropped_at` | `timestamptz` | nullable |
| Unique | | `(module_id, student_id)` |

### 4.3 Activities and planner

#### `activities`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `type` | `varchar(16)` | `NOT NULL`, check in `COURSE`, `TD`, `TP`, `PROJECT`, `EXAM` |
| `title` | `varchar(200)` | `NOT NULL` |
| `description` | `text` | nullable |
| `starts_at` | `timestamptz` | nullable |
| `due_at` | `timestamptz` | nullable for `COURSE`; required for `TD`, `TP`, `PROJECT`, `EXAM` (service rule) |
| `estimated_hours` | `numeric(5,2)` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `weight` | `numeric(5,2)` | `NOT NULL DEFAULT 0`, check `0–100` (module coefficient) |
| `manual_priority` | `smallint` | nullable, check 1–5; overrides the computed priority |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'DRAFT'`, check in `DRAFT`, `PUBLISHED`, `CLOSED`, `ARCHIVED` |
| `allow_student_groups` | `boolean` | `NOT NULL DEFAULT true` (project setting) |
| `max_group_size` | `smallint` | nullable, check `> 0` |
| `created_by` | `uuid` | `NOT NULL` FK → `users` |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `activity_attachments`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `activity_id` | `uuid` | `NOT NULL` FK → `activities`, `ON DELETE CASCADE` |
| `file_name` | `varchar(255)` | original name, display only |
| `storage_key` | `varchar(255)` | `NOT NULL`, unique; generated path on disk |
| `content_type` | `varchar(128)` | `NOT NULL` |
| `size_bytes` | `bigint` | `NOT NULL`, check `> 0` |
| `checksum_sha256` | `varchar(64)` | `NOT NULL` |
| `uploaded_by` | `uuid` | `NOT NULL` FK → `users` |
| `created_at` | `timestamptz` | `NOT NULL` |

#### `activity_completions`

Tracks each student's personal progress and remaining effort on non-group activities (`COURSE`, `TD`, `TP`, `EXAM`) so the workload calculator and planner know what is finished.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `activity_id` | `uuid` | `NOT NULL` FK → `activities`, `ON DELETE CASCADE` |
| `student_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'NOT_STARTED'`, check in `NOT_STARTED`, `IN_PROGRESS`, `COMPLETED` |
| `remaining_hours` | `numeric(5,2)` | nullable, check `>= 0` (null defaults to `activities.estimated_hours`; `0` when `COMPLETED`) |
| `completed_at` | `timestamptz` | nullable |
| `updated_at` | `timestamptz` | `NOT NULL` |
| Unique | | `(activity_id, student_id)` |

### 4.4 Groups

#### `project_groups`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `activity_id` | `uuid` | `NOT NULL` FK → `activities` (must be type `PROJECT`, enforced in service) |
| `name` | `varchar(120)` | `NOT NULL`; case-insensitive unique `(activity_id, lower(name))` |
| `invite_code` | `varchar(16)` | `NOT NULL`, unique, uppercase alphanumeric |
| `invite_code_expires_at` | `timestamptz` | nullable |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'FORMING'`, check in `FORMING`, `ACTIVE`, `SUBMITTED`, `ARCHIVED` |
| `last_activity_at` | `timestamptz` | denormalized for at-risk queries; updated on domain events |
| `created_by` | `uuid` | `NOT NULL` FK → `users` |
| `version` | `bigint` | `NOT NULL DEFAULT 0` (`@Version`) |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `group_members`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `group_id` | `uuid` | `NOT NULL` FK → `project_groups`, `ON DELETE CASCADE` |
| `activity_id` | `uuid` | `NOT NULL` FK → `activities` (matches `project_groups.activity_id`) |
| `student_id` | `uuid` | `NOT NULL` FK → `users` |
| `role` | `varchar(8)` | `NOT NULL DEFAULT 'MEMBER'`, check in `LEADER`, `MEMBER` |
| `joined_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| `left_at` | `timestamptz` | nullable (leaving clears `assignee_member_id` on non-`APPROVED` tasks) |
| Unique | | `(group_id, student_id)` |

**One active leader per group** and **at most one active group per student per project activity** are enforced by partial unique indexes:

```sql
CREATE UNIQUE INDEX ux_group_one_active_leader
    ON group_members (group_id)
    WHERE role = 'LEADER' AND left_at IS NULL;

CREATE UNIQUE INDEX ux_group_one_active_member_per_activity
    ON group_members (activity_id, student_id)
    WHERE left_at IS NULL;
```

#### `group_invite_redemptions`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `group_id` | `uuid` | `NOT NULL` FK → `project_groups`, `ON DELETE CASCADE` |
| `invite_code` | `varchar(16)` | `NOT NULL` |
| `student_id` | `uuid` | `NOT NULL` FK → `users` |
| `redeemed_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| Unique | | `(invite_code, student_id)` — makes a code single-use per student |

This table is an addition beyond the original table list; it enforces the invite-code single-use acceptance criterion without overloading group membership history.

### 4.5 Tasks, comments, submissions

#### `tasks`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `group_id` | `uuid` | `NOT NULL` FK → `project_groups`, `ON DELETE CASCADE` |
| `title` | `varchar(200)` | `NOT NULL` |
| `description` | `text` | nullable |
| `assignee_member_id` | `uuid` | nullable FK → `group_members`; must belong to the same group (service rule) |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'PENDING'`, check in `PENDING`, `IN_PROGRESS`, `COMPLETED`, `SUBMITTED`, `APPROVED` |
| `progress_percent` | `smallint` | `NOT NULL DEFAULT 0`, check 0–100; lets a task be “50% done” for weighted progress |
| `weight` | `numeric(5,2)` | `NOT NULL`, check `> 0 AND <= 100` |
| `estimated_hours` | `numeric(6,2)` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `due_at` | `timestamptz` | nullable |
| `completed_at` | `timestamptz` | nullable |
| `submitted_at` | `timestamptz` | nullable |
| `approved_at` | `timestamptz` | nullable |
| `is_milestone` | `boolean` | `NOT NULL DEFAULT false` (heatmap columns) |
| `blocked_by_task_id` | `uuid` | nullable FK → `tasks` (self-reference, `ON DELETE SET NULL`) |
| `created_by` | `uuid` | `NOT NULL` FK → `users` |
| `version` | `bigint` | `NOT NULL DEFAULT 0` (`@Version`) |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

**Rule:** the sum of `weight` for a project group’s tasks must be 100 when the group transitions from `FORMING` to `ACTIVE` (and on task mutations while `ACTIVE`). It is not a database constraint because tasks are added incrementally while `FORMING`.

#### `task_comments`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `task_id` | `uuid` | `NOT NULL` FK → `tasks`, `ON DELETE CASCADE` |
| `author_id` | `uuid` | `NOT NULL` FK → `users` |
| `parent_comment_id` | `uuid` | nullable FK → `task_comments`, `ON DELETE CASCADE` |
| `body` | `text` | `NOT NULL` |
| `created_at` | `timestamptz` | `NOT NULL` |
| `edited_at` | `timestamptz` | nullable |
| `deleted_at` | `timestamptz` | nullable (soft delete keeps thread structure) |

#### `task_submissions`

One submission record per task; every re-submission adds a version.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `task_id` | `uuid` | `NOT NULL` FK → `tasks`, `ON DELETE CASCADE`, **unique** |
| `submitted_by` | `uuid` | `NOT NULL` FK → `users` |
| `status` | `varchar(24)` | `NOT NULL DEFAULT 'DRAFT'`, check in `DRAFT`, `SUBMITTED`, `UNDER_REVIEW`, `CHANGES_REQUESTED`, `RESUBMITTED`, `APPROVED` |
| `current_version_no` | `integer` | `NOT NULL DEFAULT 0` |
| `submitted_at` | `timestamptz` | nullable |
| `reviewed_by` | `uuid` | nullable FK → `users` |
| `reviewed_at` | `timestamptz` | nullable |
| `version` | `bigint` | `NOT NULL DEFAULT 0` (`@Version`) |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `submission_versions`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `submission_id` | `uuid` | `NOT NULL` FK → `task_submissions`, `ON DELETE CASCADE` |
| `version_no` | `integer` | `NOT NULL`, check `> 0`; unique `(submission_id, version_no)` |
| `file_name` | `varchar(255)` | `NOT NULL` |
| `storage_key` | `varchar(255)` | `NOT NULL`, unique |
| `content_type` | `varchar(128)` | `NOT NULL` |
| `size_bytes` | `bigint` | `NOT NULL`, check `> 0` |
| `checksum_sha256` | `varchar(64)` | `NOT NULL` |
| `notes` | `text` | nullable |
| `created_by` | `uuid` | `NOT NULL` FK → `users` |
| `created_at` | `timestamptz` | `NOT NULL` |

### 4.6 Evaluation

#### `evaluations`

Teacher feedback attached to a submission, a group, or an individual group member.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `submission_id` | `uuid` | nullable FK → `task_submissions`, `ON DELETE CASCADE` |
| `group_id` | `uuid` | nullable FK → `project_groups`, `ON DELETE CASCADE` |
| `member_id` | `uuid` | nullable FK → `group_members`, `ON DELETE CASCADE` |
| `evaluator_id` | `uuid` | `NOT NULL` FK → `users` |
| `score` | `numeric(5,2)` | nullable, check `>= 0` |
| `max_score` | `numeric(5,2)` | `NOT NULL DEFAULT 100`, check `> 0` |
| `feedback` | `text` | nullable |
| `evaluated_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| Check | | `submission_id IS NOT NULL OR group_id IS NOT NULL OR member_id IS NOT NULL` |

#### `grades`

Final numeric outcome per student and activity/module.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `student_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `activity_id` | `uuid` | nullable FK → `activities` (null = module-level grade) |
| `score` | `numeric(5,2)` | `NOT NULL`, check `>= 0` |
| `max_score` | `numeric(5,2)` | `NOT NULL DEFAULT 20`, check `> 0` |
| `source` | `varchar(16)` | `NOT NULL DEFAULT 'TEACHER'`, check in `TEACHER`, `PEER`, `SYSTEM` |
| `published_at` | `timestamptz` | nullable |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

Unique indexes (NULL-safe):

```sql
CREATE UNIQUE INDEX ux_grades_activity ON grades (module_id, student_id, activity_id)
    WHERE activity_id IS NOT NULL;
CREATE UNIQUE INDEX ux_grades_module ON grades (module_id, student_id)
    WHERE activity_id IS NULL;
```

#### `peer_reviews`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `group_id` | `uuid` | `NOT NULL` FK → `project_groups`, `ON DELETE CASCADE` |
| `reviewer_member_id` | `uuid` | `NOT NULL` FK → `group_members` |
| `reviewee_member_id` | `uuid` | `NOT NULL` FK → `group_members` |
| `task_id` | `uuid` | nullable FK → `tasks` |
| `score` | `numeric(5,2)` | `NOT NULL`, check 0–100 |
| `comment` | `text` | nullable |
| `created_at` | `timestamptz` | `NOT NULL` |
| Unique | | `(group_id, reviewer_member_id, reviewee_member_id)` |
| Check | | `reviewer_member_id <> reviewee_member_id` |

### 4.7 Resources

#### `materials`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `activity_id` | `uuid` | nullable FK → `activities` |
| `title` | `varchar(200)` | `NOT NULL` |
| `description` | `text` | nullable |
| `type` | `varchar(20)` | `NOT NULL`, check in `COURSE_PDF`, `TP`, `TD`, `EXAM_PAPER`, `CORRECTION`, `REFERENCE`, `OTHER` |
| `visibility` | `varchar(16)` | `NOT NULL DEFAULT 'OFFICIAL'`, check in `OFFICIAL`, `SHARED`, `PRIVATE` |
| `status` | `varchar(20)` | `NOT NULL DEFAULT 'DRAFT'`, check in `DRAFT`, `PENDING_APPROVAL`, `PUBLISHED`, `ARCHIVED` |
| `uploaded_by` | `uuid` | `NOT NULL` FK → `users` |
| `approved_by` | `uuid` | nullable FK → `users` |
| `current_version_no` | `integer` | `NOT NULL DEFAULT 0` |
| `version` | `bigint` | `NOT NULL DEFAULT 0` (`@Version`) |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `material_versions`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `material_id` | `uuid` | `NOT NULL` FK → `materials`, `ON DELETE CASCADE` |
| `version_no` | `integer` | `NOT NULL`, check `> 0`; unique `(material_id, version_no)` |
| `file_name` | `varchar(255)` | `NOT NULL` |
| `storage_key` | `varchar(255)` | `NOT NULL`, unique |
| `content_type` | `varchar(128)` | `NOT NULL` |
| `size_bytes` | `bigint` | `NOT NULL`, check `> 0` |
| `checksum_sha256` | `varchar(64)` | `NOT NULL` |
| `page_count` | `integer` | nullable (PDF only) |
| `notes` | `text` | nullable |
| `created_by` | `uuid` | `NOT NULL` FK → `users` |
| `created_at` | `timestamptz` | `NOT NULL` |

#### `material_chunks`

Page-aware chunks produced by the PDF pipeline; the retrieval index is built from these rows.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `material_version_id` | `uuid` | `NOT NULL` FK → `material_versions`, `ON DELETE CASCADE` |
| `page_number` | `integer` | `NOT NULL`, check `> 0` |
| `ordinal` | `integer` | `NOT NULL`, check `>= 0`; unique `(material_version_id, ordinal)` |
| `content` | `text` | `NOT NULL` |
| `token_count` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `created_at` | `timestamptz` | `NOT NULL` |

Optional accelerator for large materials: a generated `tsvector` column plus a GIN index. The pure-Java TF-IDF index remains the reference implementation.

### 4.8 Exam preparation

#### `quizzes`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `material_version_id` | `uuid` | nullable FK → `material_versions` (exact source PDF version) |
| `activity_id` | `uuid` | nullable FK → `activities` (if it prepares for a specific exam) |
| `title` | `varchar(200)` | `NOT NULL` |
| `description` | `text` | nullable |
| `difficulty` | `varchar(8)` | `NOT NULL DEFAULT 'MEDIUM'`, check in `EASY`, `MEDIUM`, `HARD` |
| `generated_by` | `varchar(8)` | `NOT NULL DEFAULT 'AI'`, check in `AI`, `TEACHER`, `STUDENT` |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'DRAFT'`, check in `DRAFT`, `PUBLISHED`, `ARCHIVED` |
| `time_limit_minutes` | `integer` | nullable, check `> 0` |
| `created_by` | `uuid` | `NOT NULL` FK → `users` |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |

#### `questions`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `quiz_id` | `uuid` | `NOT NULL` FK → `quizzes`, `ON DELETE CASCADE` |
| `type` | `varchar(16)` | `NOT NULL`, check in `MCQ`, `TRUE_FALSE`, `SHORT_ANSWER`, `EXERCISE` |
| `prompt` | `text` | `NOT NULL` |
| `options` | `jsonb` | nullable; MCQ choices as a JSON array |
| `correct_answer` | `jsonb` | `NOT NULL` |
| `explanation` | `text` | nullable |
| `concept` | `varchar(120)` | `NOT NULL` (mastery key, e.g. `multithreading`) |
| `points` | `numeric(4,2)` | `NOT NULL DEFAULT 1`, check `> 0` |
| `source_material_version_id` | `uuid` | nullable FK → `material_versions` |
| `source_page` | `integer` | nullable, check `> 0` |
| `position` | `integer` | `NOT NULL DEFAULT 0` |
| Unique | | `(quiz_id, position)` |

#### `quiz_attempts`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `quiz_id` | `uuid` | `NOT NULL` FK → `quizzes`, `ON DELETE CASCADE` |
| `student_id` | `uuid` | `NOT NULL` FK → `users` |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'IN_PROGRESS'`, check in `IN_PROGRESS`, `SUBMITTED`, `ABANDONED` |
| `started_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| `submitted_at` | `timestamptz` | nullable |
| `score` | `numeric(5,2)` | nullable |
| `max_score` | `numeric(5,2)` | nullable |
| `duration_seconds` | `integer` | nullable, check `>= 0` |

#### `answers`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `attempt_id` | `uuid` | `NOT NULL` FK → `quiz_attempts`, `ON DELETE CASCADE` |
| `question_id` | `uuid` | `NOT NULL` FK → `questions`, `ON DELETE CASCADE` |
| `response` | `jsonb` | nullable (unanswered) |
| `is_correct` | `boolean` | nullable until graded |
| `points_awarded` | `numeric(4,2)` | nullable, check `>= 0` |
| `feedback` | `text` | nullable |
| `answered_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| Unique | | `(attempt_id, question_id)` |

#### `generated_questions`

Generated question bank persisted with `APPROVED` status by the generating teacher and not attached to a quiz; a separate review workflow is not implemented in M6.

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `material_version_id` | `uuid` | `NOT NULL` FK → `material_versions`, `ON DELETE CASCADE` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules` |
| `concept` | `varchar(120)` | `NOT NULL` |
| `type` | `varchar(16)` | `NOT NULL`, same check as `questions.type` |
| `prompt` | `text` | `NOT NULL` |
| `payload` | `jsonb` | `NOT NULL` (options, answer, explanation, source page) |
| `source_page` | `integer` | nullable |
| `status` | `varchar(16)` | `NOT NULL DEFAULT 'PENDING'`, check in `PENDING`, `APPROVED`, `REJECTED` |
| `reviewed_by` | `uuid` | nullable FK → `users` |
| `created_at` | `timestamptz` | `NOT NULL` |

#### `study_sessions`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `student_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules` |
| `activity_type` | `varchar(16)` | `NOT NULL`, check in `QUIZ`, `FLASHCARD`, `READING`, `EXERCISE`, `OTHER` |
| `source_id` | `uuid` | nullable (quiz id, material id, …) |
| `started_at` | `timestamptz` | `NOT NULL` |
| `ended_at` | `timestamptz` | nullable |
| `minutes` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |

#### `concept_mastery`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `student_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `concept` | `varchar(120)` | `NOT NULL` |
| `mastery` | `numeric(5,2)` | `NOT NULL DEFAULT 0`, check 0–100 |
| `attempts` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `correct_answers` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `last_evaluated_at` | `timestamptz` | nullable |
| Unique | | `(student_id, module_id, concept)` |

#### `review_cards` (SM-2 state)

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `student_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `module_id` | `uuid` | `NOT NULL` FK → `modules`, `ON DELETE CASCADE` |
| `source_type` | `varchar(12)` | `NOT NULL`, check in `QUESTION`, `FLASHCARD` |
| `source_id` | `uuid` | `NOT NULL` (question id or flashcard id) |
| `concept` | `varchar(120)` | `NOT NULL` |
| `ease_factor` | `numeric(4,2)` | `NOT NULL DEFAULT 2.50`, check `>= 1.30` |
| `interval_days` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `repetitions` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `lapses` | `integer` | `NOT NULL DEFAULT 0`, check `>= 0` |
| `due_at` | `timestamptz` | `NOT NULL` |
| `last_reviewed_at` | `timestamptz` | nullable |
| `created_at`, `updated_at` | `timestamptz` | `NOT NULL` |
| Unique | | `(student_id, source_type, source_id)` |

### 4.9 Notifications and tracking

#### `notifications`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `school_id` | `uuid` | `NOT NULL` FK → `schools` |
| `user_id` | `uuid` | `NOT NULL` FK → `users`, `ON DELETE CASCADE` |
| `type` | `varchar(40)` | `NOT NULL` (e.g. `DEADLINE_SOON`, `TASK_ASSIGNED`, `SUBMISSION_FEEDBACK`) |
| `title` | `varchar(200)` | `NOT NULL` |
| `body` | `text` | `NOT NULL` |
| `payload` | `jsonb` | nullable (deep-link ids) |
| `read_at` | `timestamptz` | nullable |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` |
| `expires_at` | `timestamptz` | nullable |
| `deliver_at` | `timestamptz` | `NOT NULL DEFAULT now()`; deferral for quiet hours |
| `dedup_key` | `varchar(200)` | nullable; unique with `(user_id, type)` when present |
| `pushed_at` | `timestamptz` | nullable; set once a deferred notification is pushed |

#### `notification_preferences`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `user_id` | `uuid` | PK, FK → `users`, `ON DELETE CASCADE` |
| `timezone` | `varchar(64)` | `NOT NULL DEFAULT 'UTC'` |
| `quiet_hours_start` | `time` | nullable |
| `quiet_hours_end` | `time` | nullable |
| `email_enabled` | `boolean` | `NOT NULL DEFAULT false` |
| `muted_types` | `text[]` | `NOT NULL DEFAULT '{}'` |
| `updated_at` | `timestamptz` | `NOT NULL` |
| Check | | quiet hours are both null or both set |

#### `activity_logs` (project history)

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `bigint` | PK, generated always as identity |
| `school_id` | `uuid` | `NOT NULL` |
| `group_id` | `uuid` | nullable FK → `project_groups`, `ON DELETE CASCADE` |
| `actor_id` | `uuid` | nullable FK → `users` (null for system events) |
| `action` | `varchar(60)` | `NOT NULL`, e.g. `TASK_CREATED`, `SUBMISSION_APPROVED` |
| `entity_type` | `varchar(40)` | `NOT NULL` |
| `entity_id` | `uuid` | nullable |
| `metadata` | `jsonb` | nullable (before/after summary) |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` |

#### `audit_logs`

| Column | Type | Constraints / notes |
| --- | --- | --- |
| `id` | `bigint` | PK, generated always as identity |
| `school_id` | `uuid` | nullable |
| `actor_id` | `uuid` | nullable FK → `users` |
| `action` | `varchar(80)` | `NOT NULL` |
| `entity_type` | `varchar(40)` | nullable |
| `entity_id` | `uuid` | nullable |
| `ip` | `inet` | nullable |
| `user_agent` | `text` | nullable |
| `metadata` | `jsonb` | nullable |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` |

Append-only by convention and Hibernate `@Immutable`; no `updated_at`, and the application never modifies or deletes rows.

---

## 5. Index catalog

Only the indexes that matter for real query paths are listed; every FK also gets a plain index where PostgreSQL does not create one automatically.

| Table | Index | Serves |
| --- | --- | --- |
| `users` | `unique (lower(email))` | login lookup |
| `refresh_tokens` | `(user_id, expires_at)`, `(family_id)`, `unique (token_hash)` | refresh/revocation |
| `modules` | `(teacher_id)`, `(semester_id)` | teacher workspace, semester view |
| `enrollments` | `unique (module_id, student_id)`, `(student_id, status)` | “my modules” |
| `activities` | `(module_id, due_at) WHERE status = 'PUBLISHED'` | dashboard, calendar, workload |
| `activities` | `(due_at) WHERE status = 'PUBLISHED'` | global upcoming deadlines |
| `activity_completions` | `unique (activity_id, student_id)`, `(student_id, status)` | workload remaining hours |
| `project_groups` | `(activity_id, status)`, `unique (invite_code)`, `unique (activity_id, lower(name))` | class overview, join by code |
| `group_members` | `(student_id)`, `(student_id) WHERE left_at IS NULL`, `unique (group_id, student_id)` | “my groups”, membership checks |
| `group_members` | `unique (group_id) WHERE role = 'LEADER' AND left_at IS NULL` | one leader |
| `group_members` | `unique (activity_id, student_id) WHERE left_at IS NULL` | one active group per project |
| `tasks` | `(group_id, status)`, `(group_id, due_at)`, `(assignee_member_id)`, `(assignee_member_id, status)`, `(blocked_by_task_id)`, `(group_id, is_milestone)` | progress, member workload, heatmap |
| `tasks` | `(due_at) WHERE status NOT IN ('APPROVED')` | overdue and upcoming work |
| `tasks` | `(group_id, is_milestone)` | heatmap columns |
| `task_comments` | `(task_id, created_at) WHERE deleted_at IS NULL`, `(author_id)`, `(parent_comment_id)` | task discussion |
| `task_submissions` | `unique (task_id)`, `(status, submitted_at)` | review queue |
| `submission_versions` | `(submission_id, version_no DESC)` | latest version |
| `evaluations` | `(submission_id)`, `(group_id)`, `(member_id)`, `(evaluator_id)` | feedback history |
| `grades` | `(student_id, published_at DESC)`, `(module_id, created_at DESC)`, unique partial indexes | transcript, module grade list |
| `peer_reviews` | `unique (group_id, reviewer, reviewee)` | one review per pair |
| `materials` | `(module_id, type, status)`, `(uploaded_by)` | resource center |
| `material_versions` | `(material_id, version_no DESC)` | version list |
| `material_chunks` | `unique (material_version_id, ordinal)`, `(material_version_id, page_number)` | retrieval pipeline |
| `quizzes` | `(module_id, status)` | module quizzes |
| `questions` | `(quiz_id, position)`, `(concept)` | quiz render, weak-topic queries |
| `quiz_attempts` | `(student_id, started_at DESC)`, `(quiz_id)` | history, analytics |
| `answers` | `unique (attempt_id, question_id)` | grading |
| `generated_questions` | `(material_version_id, status)` | AI review queue |
| `study_sessions` | `(student_id, started_at DESC)`, `(module_id)` | readiness, insights |
| `concept_mastery` | `unique (student_id, module_id, concept)` | weak concepts |
| `review_cards` | `(student_id, due_at)` | “review today” |
| `notifications` | `(user_id, read_at, created_at DESC)` | inbox, unread badge |
| `notifications` | `(user_id, deliver_at, created_at DESC)` | deferred delivery visibility |
| `notifications` | `(deliver_at, pushed_at) WHERE pushed_at IS NULL` | deferred release scan |
| `notifications` | `unique (user_id, type, dedup_key) WHERE dedup_key IS NOT NULL` | notification dedup |
| `notification_preferences` | `(timezone) WHERE quiet_hours_start IS NOT NULL` | quiet-hours policy lookup |
| `activity_logs` | `(group_id, created_at DESC)`, `(school_id, created_at DESC)`, `(actor_id, created_at DESC)` | project history, inactivity |
| `audit_logs` | `(school_id, created_at DESC)`, `(actor_id, created_at DESC)`, `(entity_type, entity_id)` | security review |

M5 heatmap and contribution queries reuse the batched `...In(...)` paths above; at pilot scale (8 groups × 6 milestones) the query-count test bounds them at 15 statements, so no additional index was added. Revisit `tasks (group_id, created_at)` and `group_members (group_id, joined_at)` after an `EXPLAIN ANALYZE` on a larger dataset.

---

## 6. Derived values (not stored)

These are computed in the service layer and never persisted as truth, to avoid stale data.

### 6.1 Weighted progress (three levels)

For a group with tasks `i`, weight `w_i`, progress `p_i ∈ [0,100]`:

If `Σ(w_i) = 0`, all three progress levels return `0`. Otherwise:

```
completion factor f_i = 0                     if status = PENDING
                        p_i / 100             if status = IN_PROGRESS
                        1                     if status ∈ {COMPLETED, SUBMITTED, APPROVED}

student progress   = Σ(w_i × f_i) / Σ(w_i)
submitted progress = Σ(w_i × [status ∈ {SUBMITTED, APPROVED}]) / Σ(w_i)
approved progress  = Σ(w_i × [status = APPROVED]) / Σ(w_i)
```

Example from the specification: Database design 20% (done), Backend 40% (50%), Frontend 25% (done), Testing 15% (pending) → `20 + 20 + 25 + 0 = 65%`.

### 6.2 Verified contribution

Every component is normalized as a **share across active group members** (`Σ_m share_m = 1` whenever the component has non-zero data):

```
accepted_effort_share_m    = member approved estimated_hours / group approved estimated_hours
deliverables_share_m       = member approved deliverables    / group approved deliverables
peer_review_share_m        = member mean peer_review score   / Σ_k member_k mean peer_review score
teacher_evaluation_share_m = member mean evaluation score    / Σ_k member_k mean evaluation score

C_m = Σ_{k ∈ active_components} (w_k / Σ_{j ∈ active_components} w_j) × share_{k,m}
```

Default weights: `0.50` accepted effort, `0.20` deliverables, `0.15` peer review, `0.15` teacher evaluation. Components with zero total across the group are excluded and their weight is redistributed proportionally across active components (if no components have data yet, all active members default to `0`). `accepted_effort_share` uses `estimated_hours` of `APPROVED` tasks, not task count, which is the anti-inflation mechanism. Teacher evaluation uses individual `evaluations.member_id` scores when present, falling back to evaluations on that member's submitted tasks. Weights are configuration, not constants in code.

### 6.3 Group velocity and projected finish

```
velocity          = Σ estimated_hours of tasks approved in the last 7 days / 7
remaining_effort  = Σ estimated_hours of tasks not APPROVED
```

Deterministic classification:
- If `remaining_effort = 0`: `ON_TRACK` (`projected_finish = today`).
- Else if `velocity > 0`: `projected_finish = today + ceil(remaining_effort / velocity)` days; `ON_TRACK` if `projected_finish ≤ deadline`, `AT_RISK` if `≤ deadline + 3 days`, otherwise `BEHIND`.
- Else (`velocity = 0`, `remaining_effort > 0`): `projected_finish = null` (no recent approved velocity); `BEHIND` if `today > deadline`, any task is overdue, or `days_until_deadline ≤ 3`; `ON_TRACK` if `project_age < 7 days` with recent `last_activity_at` (within 3 days) and no overdue tasks; otherwise `AT_RISK`.

### 6.4 Priority score (scheduler)

```
urgency       = 1 / max(days_until_due, 1)
priority      = weight × urgency / max(remaining_hours, 0.5)
```

The scheduler greedily fills daily capacity in descending priority order; it reports collisions when a week’s required hours exceed available capacity.

### 6.5 SM-2

```
q ∈ [0,5]
EF' = EF + (0.1 − (5−q) × (0.08 + (5−q) × 0.02)),   EF' ≥ 1.30
if q < 3:  repetitions = 0, interval = 1 day
else if repetitions = 0: interval = 1
else if repetitions = 1: interval = 6
else: interval = round(interval × EF')
```

### 6.6 Exam readiness

```
readiness = 0.35 × quiz_performance
          + 0.20 × topic_coverage
          + 0.20 × recency
          + 0.15 × exercise_completion
          + 0.10 × revision_activity
```

All components normalized to `[0,100]`; recency uses exponential decay over the last 14 days. The API labels the result as an estimate.

---

## 7. Integrity rules enforced in services

| Rule | Why not a DB constraint |
| --- | --- |
| `project_groups.activity_id` must reference an activity of type `PROJECT` | Cross-row check; a trigger would duplicate domain logic |
| `tasks.assignee_member_id` belongs to `tasks.group_id` | Cross-table membership check |
| Task weights sum to 100 per group | Tasks are edited incrementally; validated on `FORMING → ACTIVE` and edits while `ACTIVE` |
| Member leaving a group | Clears `tasks.assignee_member_id` on non-`APPROVED` tasks in the same transaction |
| `group_members.activity_id` matches `project_groups.activity_id` | Enforces one active group per student per project via partial unique index |
| `modules.teacher_id` holds role `TEACHER` | Cross-table role check |
| `peer_reviews` members belong to the same group | Cross-table check |
| Submission state transitions | Business workflow; invalid transitions must return a domain error |
| One current academic year/semester per school | Requires a transaction; partial unique index could be added later |
| `review_cards.source_id` points to a question or flashcard | Polymorphic reference by design |
| Uploaded file type and size | Content inspection, not SQL |

---

## 8. Migration strategy

- One Flyway migration per milestone, never edited after being applied:
  `V1__identity_and_academic_structure.sql`, `V2__activities.sql`, `V2.1__activity_hardening.sql`, `V3__groups_and_tasks.sql`, `V4__evaluation.sql`, `V5__resources.sql`, `V6__exam_coach.sql`, `V7__notification_delivery_and_audit.sql`.
- `V2__activities.sql` also creates the basic `notifications` inbox used by M2; the delivery engine, preferences and quiet hours arrive in M7.
- Seed data lives in `R__seed_roles.sql` (repeatable); the profile-gated demo dataset is created by `DemoDataSeeder` when `app.demo.enabled=true` and is never loaded in production.
- `spring.jpa.hibernate.ddl-auto=validate`; Hibernate never owns the schema.
- Expand/contract for breaking changes: add nullable column → backfill → switch reads → drop old column in a later release.
- Indexes are created in the same migration as the table they serve; new query paths require an `EXPLAIN` review before adding an index.
- The schema is validated in CI by starting PostgreSQL with Testcontainers and running all migrations from scratch.

---

## 9. Additions to the original table list

The specification's table list is fully covered. These additions are required to make it implementable:

| Addition | Reason |
| --- | --- |
| `refresh_tokens` | Rotating refresh tokens and `family_id` for JWT logout/family revocation |
| `activity_completions` | Per-student completion and remaining hours for non-group activities (`TD`, `TP`, `COURSE`, `EXAM`) |
| `evaluations.member_id` | Individual member teacher evaluation input for verified contribution |
| `tasks.progress_percent` | Needed to represent “50% done” in the 65% weighted-progress example |
| `tasks.is_milestone` | Heatmap columns without a separate milestones table |
| `tasks.blocked_by_task_id` | Health indicator “one task blocks the final submission” |
| `project_groups.invite_code`, `invite_code_expires_at`, `group_invite_redemptions` | Join-by-code flow with single-use codes |
| `project_groups.last_activity_at` | Fast inactive-group queries |
| `activities.allow_student_groups`, `max_group_size` | Per-project group-formation setting |
| `quizzes.activity_id`, `quizzes.material_version_id`, `questions.source_material_version_id`, `questions.source_page` | Grounding, reproducible citations and exam linkage |
| `material_chunks` | Page-aware chunks for retrieval and citation validation |
| `notification_preferences.muted_types` | Per-type notification preferences |
| `users.status`, `users.locale` | Account lifecycle and formatting |

---

## 10. Open questions to confirm before M1

1. Should a module allow several teachers (team-taught)? Current design: one `teacher_id`. Adding `module_teachers` later is a non-breaking migration.
2. Are grades on a 0–20 scale (common in the target university) or 0–100? Current default `max_score = 20` for module grades, 100 for peer reviews and quizzes.
3. Should students be able to create private quizzes from any material, or only from materials of modules they are enrolled in? Assumed: enrolled modules only.
4. Is one leader per group enough, or are co-leaders needed? Current design: exactly one active leader.
5. Should `activity_logs` be retained forever, or archived per academic year? Assumed: forever for the pilot; partition by year later.
