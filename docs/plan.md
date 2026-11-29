# UniFlow — Implementation Plan

**Goal:** deliver a demo-ready, tested, full-Java academic platform in 8 weeks, with Group Intelligence as the protected differentiator.
**Baseline:** milestones M0–M6 are complete and verified (scaffold, Docker, identity, academic structure, activities, planner, groups, weighted progress, submissions, teacher workspace, group intelligence and Exam Coach).
**Working assumption:** one developer, 15–20 focused hours per week. If you have more time, pull work forward; if less, follow the cut list in §7.

---

## 1. Scope and sequencing

| Tier | Content | When |
| --- | --- | --- |
| **MVP (must ship)** | Auth and roles, academic structure, activities, groups, weighted progress, teacher dashboard, submissions and review | M1–M4 |
| **Wow (choose 2–3)** | Group intelligence (contribution + health + risk), smart scheduler, class heatmap, Exam Coach (PDF → quiz + SM-2) | M5–M6 |
| **Future** | Git tracking, gamification, study partners, performance insights, multi-school UI | after the demo |

**Recommended wow selection:** Group Intelligence + Smart Scheduler + Exam Coach (quizzes and SM-2 first, grounded assistant last). This matches the specification’s advice and protects the strongest differentiator.

**What gets cut first if time slips:** grounded course assistant → class heatmap polish → smart scheduler → Git tracking. Never cut weighted progress, contribution, or the submission workflow; they are the core of the grade.

---

## 2. Milestones

### M0 — Foundation (done)

**Delivered**

- Maven multi-module project: `shared`, `backend`, `desktop`.
- Spring Boot 3.5 / Java 21 skeleton with deny-by-default security, validation error envelope, actuator health, Flyway.
- JavaFX client with a backend connectivity check.
- Optimized multi-stage Docker image (non-root, JRE Alpine, layered jar, cache mount), plus a distroless variant for comparison. The traditional single-stage baseline was measured and its Dockerfile removed.
- Docker Compose with PostgreSQL 16, persistent volumes, healthchecks, read-only backend rootfs.
- `docs/database-schema.md`, `docs/architecture.md`, `docs/plan.md`.
- Integration test with Testcontainers; verified health, persistence across a DB restart, non-root identity, read-only rootfs.

**Acceptance criteria — met**

- `mvn test` green.
- `docker compose up -d` healthy.
- `GET /api/v1/ping` returns 200 without authentication; protected paths reject anonymous callers with `401` and an `ApiError` JSON body.
- Data survives a database container restart.

---

### M1 — Identity and academic structure (done)

**Goal:** a real login and the academic hierarchy, so every later feature has an owner and a container.

**Deliverables — met**

- Flyway `V1__identity_and_academic_structure.sql` and `R__seed_roles.sql`.
- Entities/repositories/services/controllers for `users`, `roles`, `user_roles`, `refresh_tokens`, `schools`, `academic_years`, `semesters`, `modules`, `enrollments`.
- `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`, `GET /api/v1/me`.
- JWT filter, `SecurityPrincipal` (user id, school id, roles), method security, ownership helpers.
- Admin endpoints for structure; teacher endpoints for their modules; student enrollment listing.
- BCrypt hashing, refresh rotation, reuse detection.
- Seed roles + a bootstrap admin (env-driven credentials, no hardcoded password).
- JavaFX desktop login screen with memory token session management and transition to dashboard.

**Acceptance criteria — met**

- A student cannot call teacher/admin endpoints (403).
- A teacher sees only their modules; a student sees only enrolled modules.
- Expired access token → 401; refresh rotates and revokes; reused revoked token revokes the family.
- Passwords are never returned or logged.
- Flyway migration runs cleanly on an empty database.

**Tests:** login success/failure, refresh rotation, role matrix, cross-tenant access, repository uniqueness.

**Demo:** log in as admin, create year → semester → module, assign a teacher, enroll students.

---

### M2 — Activities, calendar, and student planner (done)

**Goal:** the student workspace from System A.

**Deliverables — met**

- Flyway `V2__activities.sql` (including `activity_completions` for tracking remaining hours on `COURSE`/`TD`/`TP`/`EXAM`).
- CRUD for activities (teacher/admin), publish/close, attachments.
- Student dashboard: all modules and activities, upcoming deadlines, filters (module, type, status, date), search.
- Calendar range endpoints (`from`/`to`, usable for month and week views), `.ics` export.
- Workload calculator (remaining hours, daily recommendation, high-workload flag).
- Basic notification records on publish (deadline delivery engine and preferences in M7).
- Desktop: login screen, dashboard, activity list, calendar view, filters.

**Acceptance criteria — met**

- The 21-hour workload example can be reproduced from seeded data.
- `.ics` opens in Google Calendar with correct UTC times.
- Filters and search combine correctly and are paginated.
- A teacher cannot publish an activity into another teacher’s module.
- No N+1: dashboard query count is bounded (assert with Hibernate statistics in a test).

**Tests:** workload math (including overdue priority), `.ics` byte folding with multibyte text, combined filters and pagination, CRUD state guards, cross-tenant admin denial, publish authorization, attachment MIME and magic-byte checks, notification ownership and title truncation, bounded dashboard query count.

**Demo:** student dashboard shows deadlines, remaining hours, and today’s recommended order. The 21-hour scenario is seeded by `ActivityIntegrationTest`.

---

### M3 — Groups, tasks, and weighted progress (done)

**Goal:** the collaboration core (System B, part 1).

**Deliverables — met**

- Flyway `V3__groups_and_tasks.sql`.
- Group creation (teacher or student, per project setting), join by invite code, leader role, member removal rules.
- Task CRUD, assignment, weights, estimated hours, due dates, `progress_percent`, milestones, blockers.
- Comments with threading.
- Weighted progress at three levels (student / submitted / approved).
- Activity log for the group.
- Desktop: group workspace, task board, task detail, progress panel.

**Acceptance criteria — met**

- The 65% weighted-progress example is reproduced exactly by a unit test.
- Task weights must sum to 100 on publish; the API returns a clear validation error otherwise.
- A student cannot read or write another group’s tasks (permission test).
- Two concurrent edits to the same task: one succeeds, one gets 409 (optimistic locking test).
- Invite code is single-use per student, uppercase, and expires if configured.

**Tests:** progress calculator (table-driven), group lifecycle, invite-code single use, membership authorization, optimistic locking, weight validation, comments.

**Demo:** create a group, assign four weighted tasks, move Backend to 50%, show 65%.

---

### M4 — Teacher workspace, submissions, and review (done)

**Goal:** the monitoring and evaluation environment (Systems C and B, part 2).

**Deliverables — met**

- Flyway `V4__evaluation.sql`.
- Class overview table for a project; at-risk list; ranking.
- Submission state machine with versions and full feedback history.
- Teacher review UI: approve, request changes, comment, grade.
- Inactive-student report (no activity for N days).
- Teacher announcements (creates notifications).
- Desktop: teacher dashboard, group drill-down, review queue, submission diff/history.

**Acceptance criteria — met**

- Invalid transitions are rejected (`CHANGES_REQUESTED → APPROVED` must fail).
- Every re-submission increments `version_no` and preserves previous files.
- Feedback history is complete and ordered.
- A teacher cannot review a group from another teacher’s module.
- Approving a submission updates the approved progress and the contribution inputs.

**Tests:** table-driven transition matrix, versioning with byte-for-byte file preservation, ordered feedback history, progress and evaluation after approval, teacher ownership across review/grades/announcements/overview, class overview, ranking, inactive report, announcements, grades, peer reviews and review queue.

**Demo:** teacher sees Group 03 at risk, opens it, requests changes, student resubmits, teacher approves.

---

### M5 — Group intelligence (done)

**Goal:** the signature differentiator.

**Deliverables — met**

- Effort-weighted verified contribution with configurable weights (`app.contribution.*`) and component breakdown.
- Peer review flow (one review per pair, anonymized labels for students, raw ids for teachers).
- Teacher member evaluations, with fallback to submission evaluations for contribution inputs.
- Group health analyzer: overdue, blocked, inactive member, workload imbalance, task/project deadline risk.
- Risk predictor: 7-day velocity, projected finish, `ON_TRACK` / `AT_RISK` / `BEHIND`.
- Class heatmap (groups × milestone tasks) with batched queries.
- Desktop: health badges, contribution breakdown, heatmap, risk explanation.
- JGit contribution adapter deliberately cut (second item on the §7 cut list).

**Acceptance criteria — met**

- The specification’s example (“80% done but one member did 5%”) is reproduced by a unit test.
- Contribution cannot be inflated by creating many tiny tasks: effort dominates and a unit test proves the bound.
- Health flags explain themselves in plain language.
- Risk prediction is deterministic for a fixed clock and dataset.
- Heatmap renders 8 groups × 6 milestones within a bounded query count.

**Tests:** contribution anti-inflation, health flag matrix, risk classification boundaries, anonymized peer reviews, permission matrix, heatmap query count.

**Demo:** open the red group; show member C at 5%, a projected finish past the deadline with the lateness explained, and the two blocking tasks.

---

### M6 — Exam Coach (done)

**Goal:** System D, in risk order: quizzes and SM-2 first, grounded assistant last.

**Deliverables — met**

- Flyway `V5__resources.sql`, `V6__exam_coach.sql`.
- Material upload, versioning, permissions, publish notifications.
- PDFBox page-aware extraction, chunking, `material_chunks`, TF-IDF index.
- Quiz generation (MCQ, true/false, short answer, exercise) with source pages.
- Quiz taking, grading, history.
- SM-2 review cards and “review today”.
- Concept mastery and weak-topic targeting.
- Readiness score with the five weighted inputs and a clear “estimate” label.
- Grounded course assistant with citation validation and fail-closed retrieval.

**Acceptance criteria — met**

- A real course PDF produces page-accurate chunks and a quiz with correct answers.
- SM-2 intervals match the reference implementation for a table of quality sequences.
- Mastery updates after each attempt and weak concepts are surfaced for revision.
- Readiness changes predictably when quiz performance or recency changes.
- Every cited page exists in the retrieved chunks; unsupported questions return “not covered”.
- The assistant never answers from outside the uploaded material.

**Tests:** chunk page mapping, TF-IDF ranking sanity, SM-2 table, readiness weights, citation validator (valid, invalid page, fabricated quote).

**Demo:** upload the teacher’s PDF, generate a quiz, answer multithreading badly, show readiness and the revision plan.

---

### M7 — Smart features, notifications, hardening

**Goal:** the “wow” polish and the non-functional requirements.

**Deliverables**

- Smart scheduler: priority score, feasible weekly plan, collision detection.
- Notification engine: deadline scan, task assigned, feedback received, exam approaching; preferences, quiet hours, muted types.
- WebSocket push + desktop reconnect and unread badge.
- Analytics: workload by module, lateness patterns, performance insights (only if time).
- Security: rate limiting on auth, upload hardening, permission test sweep, dependency audit.
- Performance: index review, `EXPLAIN` on dashboard queries, N+1 fixes.
- Concurrency test for group updates.

**Acceptance criteria**

- Scheduler never exceeds daily capacity and reports collisions.
- Quiet hours suppress delivery inside the window and release afterwards.
- WebSocket notification arrives in under 2 seconds after the triggering commit.
- Permission matrix test suite is green.
- No endpoint leaks another school’s data.

**Tests:** scheduler feasibility, quiet-hours boundaries, WebSocket integration, permission matrix, concurrency.

---

### M8 — Testing, deployment, demo

**Goal:** make it presentable and reproducible.

**Deliverables**

- End-to-end smoke tests for the demo path.
- Seed/demo dataset: one year, one semester, four modules, eight groups, realistic tasks and submissions.
- Final Docker images and Compose; backup/restore instructions.
- README with setup, demo accounts, architecture diagram, image-size results.
- Recorded 5-minute demo; slides with the algorithm tests and package structure.
- Pilot checklist for 20–30 classmates.

**Acceptance criteria**

- A fresh clone runs with three commands: `cp .env.example .env`, `docker compose up -d --build`, `mvn -pl desktop -am javafx:run`.
- Demo script completes in under 5 minutes without manual database edits.
- All tests green from a clean database.
- The image comparison table in `docs/architecture.md` is reproducible with the documented commands.

---

## 3. Timeline

| Week | Milestone | Output |
| --- | --- | --- |
| 0 (done) | M0 | Scaffold, Docker, design docs |
| 1 (done) | M1 | Auth, roles, academic structure |
| 2 (done) | M2 | Activities, dashboard, calendar, workload |
| 3 (done) | M3 | Groups, tasks, weighted progress |
| 4 (done) | M4 | Teacher workspace, submissions, review |
| 5 (done) | M5 | Contribution, health, risk, heatmap |
| 6 (done) | M6 | PDF ingestion, quizzes, SM-2, mastery, readiness |
| 7 | M7 | Scheduler, notifications, WebSocket, hardening |
| 8 | M8 | Tests, seed data, docs, demo, pilot |

If Exam Coach slips, ship quizzes + SM-2 and drop the grounded assistant. Contribution, health and risk are already shipped and are not on the cut list.

---

## 4. Critical path

```
M1 auth/structure → M2 activities → M3 groups/tasks → M4 submissions/review
                                                        ↓
                                              M5 group intelligence
                                                        ↓
                                              M6 exam coach
                                                        ↓
                                              M7 notifications/scheduler
                                                        ↓
                                                   M8 demo
```

- M1 is a hard gate: every later feature needs identity and modules.
- M3’s weighted progress is a hard gate for M4 and M5.
- M6 can start in parallel with M5 only after M4’s submission model is stable.
- Notifications (M7) depend on events from M2–M6; design the event names early.

---

## 5. Definition of Done (every milestone)

A milestone is done only when all of these are true:

1. Flyway migration applied from an empty database and from the previous version.
2. Unit tests for new calculations; integration test for the main flow.
3. Permission test proving the new endpoints cannot be used by the wrong role or another group/school.
4. API errors use `ApiError` with a stable code.
5. No N+1 on the main list/dashboard query (verified).
6. Desktop screen is usable at 1280×720 and handles API errors without freezing.
7. `mvn verify` green.
8. `docs/architecture.md` updated if a decision changed.
9. Demo path for the milestone works from seeded data.

---

## 6. Risk register

| Risk | Impact | Likelihood | Mitigation |
| --- | --- | --- | --- |
| Exam Coach retrieval quality is poor on scanned PDFs | High | Medium | Detect text-less PDFs and reject with a clear message; keep TF-IDF quiz fallback; do the assistant last |
| Scope creep from “small” features | High | High | Tier discipline; cut list in §7; no new table without a doc update |
| JWT/security bugs | High | Medium | Permission matrix tests, deny-by-default, security review at M4 and M7 |
| JavaFX UI takes longer than expected | Medium | High | Simple layouts, no animation; reuse one task/group view; CSS theme already in place |
| Docker build too slow on the demo machine | Medium | Low | Layer cache + Maven cache mount; pre-built images; demo from the optimized image |
| PostgreSQL volume password mismatch after changing `.env` | Low | Medium | Document that changing the password requires recreating the volume or `ALTER ROLE` |
| Notification storms during deadline week | Medium | Medium | Deduplicate by `(user, type, entity)` and respect quiet hours |
| Contribution formula disputes | Medium | Medium | Show the breakdown per component; weights are configuration, not hidden |
| Time lost to environment issues | Medium | Medium | M0 already fixed the toolchain; Testcontainers + Compose reproducible |
| Demo data looks fake or too clean | Low | Medium | Seed realistic French/English module names, mixed progress, one red group |

---

## 7. Cut list (in order)

1. Grounded course assistant (keep quizzes + SM-2).
2. Git contribution tracking.
3. Gamification and study partners.
4. Performance insights.
5. Heatmap animations and visual polish.
6. Smart scheduler (keep workload totals).
7. Email notifications (in-app only).

Never cut: weighted progress, verified contribution, group health/risk, submission workflow, permission tests.

---

## 8. Test plan summary

| Area | Unit | Integration | Security | Concurrency |
| --- | --- | --- | --- | --- |
| Auth | token parsing, expiry | login/refresh/logout | role matrix, revoked token | — |
| Academic | — | structure CRUD, enrollment | teacher ownership | — |
| Activities | workload, priority, `.ics` | dashboard query count | publish ownership | — |
| Groups/tasks | progress, contribution, risk, health | group flow, invite code | cross-group access | optimistic lock |
| Submissions | state machine | versioning, feedback history | teacher ownership | concurrent review |
| Exam | SM-2, readiness, TF-IDF, citation | PDF ingest → quiz → attempt | material permissions | — |
| Notifications | quiet hours, dedup | WebSocket delivery | user isolation | — |

Run `mvn verify` locally and in CI. Time-dependent services take an injected `Clock`; unit tests use a fixed clock and integration tests use the UTC system clock.

---

## 9. Demo script (5 minutes)

| Time | Action | What the audience sees |
| --- | --- | --- |
| 0:00 | Teacher logs in, opens the Java project | Eight groups, heatmap, one red group |
| 0:45 | Open the red group | Member C at 5% contribution, projected finish 4 days late, two overdue tasks, one blocker |
| 1:45 | Switch to the student dashboard | 21 h remaining, today’s plan ordered by priority |
| 2:45 | Open the group task board | Weighted progress 65%, Backend at 50%, comments and versions |
| 3:30 | Teacher requests changes; student resubmits | State machine and version history; live notification |
| 4:00 | Upload a course PDF, generate a quiz | Questions with source pages |
| 4:30 | Answer multithreading badly | Readiness drops, weak concept appears, revision plan updates |
| 4:50 | Show tests and package structure | Algorithm tests, ArchUnit, image comparison |

Prepare a fallback recording in case the live demo fails.

---

## 10. Pilot plan

1. Admin creates the 2026–2027 year, semester 5, four modules, demo accounts.
2. Invite 20–30 classmates and 2–3 teachers.
3. Teachers create one real TP and one real project with groups.
4. Run for two weeks; collect:
   - time to create a project and groups,
   - whether students understand their daily plan,
   - whether teachers open the at-risk list,
   - false positives in risk detection,
   - PDF quality issues.
5. Add a short feedback form; include results and quotes in the final presentation.
6. Reset demo data before the defense; keep pilot data in a separate database.

---

## 11. Next actions (start of M7)

1. Add `V7__notification_delivery_and_audit.sql` for notification preferences and append-only audit logs.
2. Build the deadline scan and event-driven notification engine with quiet hours and muted types.
3. Add WebSocket push with JWT handshake, heartbeat, reconnect and unread badge.
4. Implement the smart scheduler with priority score, feasible weekly plan and collision detection.
5. Run the security sweep (rate limiting, upload hardening, permission matrix) and index review.
6. Add unit/integration tests, docs update, five reviews, fixes, then commit and push M7.
