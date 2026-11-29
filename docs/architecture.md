# UniFlow — Architecture

**Stack:** Java 21 · Spring Boot 3.5 · PostgreSQL 16 · JavaFX 21 · Maven · Docker
**Style:** modular monolith + REST/WebSocket API + desktop client
**Status:** target architecture; M0–M8 implement all 37 target tables, raw WebSocket delivery and the reproducible demo stack. M5 group intelligence lives in `group.application`/`group.domain`; `resource` and `exam` arrived in M6; M7 adds `audit`, notification preferences, dispatcher, deadline scan and the smart scheduler. The separate `analytics` package remains a future refactor.

---

## 1. Goals and constraints

| Goal | Consequence |
| --- | --- |
| Full-Java project | Spring Boot backend and JavaFX desktop client; no React, Python, Redis or MinIO |
| One deployable backend | Modular monolith, one Spring Boot process, one database |
| Desktop UI outside Docker | JavaFX runs on the student/teacher machine and talks to the API over HTTP |
| Retrieval | pure-Java TF-IDF over `material_chunks`; LLM provider is a future target |
| Swappable storage | `StorageService` interface with a local-filesystem implementation |
| Multi-school later | `school_id` on tenant-owned tables and in the security principal from day one |
| Demoable in 5 minutes | Group intelligence first, then planner, then Exam Coach |

**Non-goals for V1:** microservices, horizontal scaling, Redis, object storage, Kubernetes, native mobile clients, multi-tenant UI.

---

## 2. System context

```mermaid
flowchart LR
    Student([Student]) --> Desktop
    Teacher([Teacher]) --> Desktop
    Admin([Admin]) --> Desktop

    subgraph Client["JavaFX desktop (outside Docker)"]
        Desktop[UniFlow Desktop]
    end

    Desktop -->|REST /api/v1| API[Spring Boot backend]
    Desktop <-->|WebSocket /ws/notifications| API

    API --> PG[(PostgreSQL 16)]
    API --> FS[(Local file storage)]
    API -.->|optional HTTPS| LLM[External LLM API]
    API -.->|optional JGit| GIT[(Git repositories)]
```

The desktop client is a thin, stateful UI. All business rules, authorization and derived calculations live in the backend, so a future web client or mobile client can reuse the same API.

---

## 3. Container view

```mermaid
flowchart TB
    subgraph Machine["Developer / demo machine"]
        subgraph DesktopBox["JavaFX process"]
            Views[JavaFX views]
            ApiClient[REST client + WebSocket client]
        end

        subgraph Compose["Docker Compose network: uniflow"]
            Backend["uniflow-backend<br/>Spring Boot 3.5 · Java 21<br/>non-root · read-only rootfs"]
            DB[("postgres:16-alpine<br/>volume: pgdata")]
            Uploads[("volume: uploads")]
        end
    end

    Views --> ApiClient
    ApiClient -->|"HTTP :8090 -> :8080"| Backend
    ApiClient <-->|"WS :8090"| Backend
    Backend -->|"JDBC :5432"| DB
    Backend --> Uploads
    Backend -.->|"HTTPS (optional)"| LLM[LLM API]
```

- Only the backend is published, bound to `127.0.0.1` by default.
- PostgreSQL is reachable only on the Compose network.
- `pgdata` survives container recreation; `uploads` holds files referenced by `storage_key`.
- The backend container runs as uid `10001`, with a read-only root filesystem, `cap_drop: ALL`, `no-new-privileges`, and a `tmpfs` for `/tmp`.

---

## 4. Code organization

### 4.1 Maven modules

```
uniflow-parent
├── shared     transport DTOs used by backend and desktop (no Spring)
├── backend    Spring Boot application, packaged as a layered executable jar
└── desktop    JavaFX client, never containerized
```

`shared` contains only records and Jackson annotations. It has no dependency on Spring, JPA or JavaFX, so both sides can depend on it safely.

### 4.2 Backend packages

```
com.uniflow.backend
├── UniFlowApplication
├── common
│   ├── error           ApiException, GlobalExceptionHandler, error codes
│   ├── security        JWT filter, principal, method-security helpers
│   └── storage         StorageService, LocalFileStorageService, StoredFile
├── config              SecurityConfig, TimeConfig
├── identity            users, roles, authentication, refresh tokens
├── academic            schools, academic years, semesters, modules, enrollments
├── activity            activities, calendar, workload, scheduler, .ics export
├── group               groups, members, tasks, comments, submissions,
│                       weighted progress, contribution, health, risk
├── evaluation          teacher evaluations, grades, peer reviews
├── exam                materials→quizzes, attempts, mastery, SM-2,
│                       readiness, AI providers, retrieval
├── resource            materials, versions, storage abstraction, PDF ingestion
├── notification        notification engine, preferences, quiet hours, WebSocket
├── analytics           class overview, heatmap, rankings, insights
└── ...                 each domain follows api / application / domain / infrastructure
```

Every domain uses the same internal shape:

```
<domain>
├── api             REST controllers, request/response DTOs
├── application     use cases, transactions, cross-domain orchestration
├── domain          entities, value objects, domain rules and calculations
└── infrastructure  Spring Data repositories, external adapters (files, LLM, Git)
```

This is a pragmatic layered-per-domain structure, not a pure hexagonal architecture. The important boundary is **domain-to-domain**, not layer-to-layer.

### 4.3 Domain responsibilities

| Package | Responsibility | Key types |
| --- | --- | --- |
| `identity` | Accounts, roles, login, token rotation | `User`, `Role`, `AuthService`, `TokenService`, `JwtFilter` |
| `academic` | Academic hierarchy and enrollment | `School`, `AcademicYear`, `Semester`, `Module`, `Enrollment` |
| `activity` | Activities and the student planner | `Activity`, `WorkloadCalculator`, `StudyScheduler`, `IcsExporter` |
| `group` | Collaboration and group intelligence | `ProjectGroup`, `GroupMember`, `Task`, `Submission`, `ProgressCalculator`, `ContributionCalculator`, `GroupHealthAnalyzer`, `RiskPredictor` |
| `evaluation` | Teacher evaluation and peer feedback | `Evaluation`, `Grade`, `PeerReview` |
| `resource` | Official and shared documents | `Material`, `MaterialVersion`, `StorageService`, `PdfTextExtractor` |
| `exam` | Exam preparation and AI | `QuizService`, `TfIdfIndex`, `QuizGenerator`, `CourseAssistantService`, `ReadinessService`, `Sm2Scheduler`, `CitationValidator` |
| `notification` | Urgency-aware notifications | `Notification`, `NotificationPreference`, `NotificationDispatcher`, `NotificationWebSocketHandler` |
| `analytics` | Read-only dashboards | `ClassOverviewQuery`, `HeatmapQuery`, `RankingQuery` |
| `common` | Cross-cutting infrastructure | `SecurityConfig`, `GlobalExceptionHandler`, `ApiError` mapping |

### 4.4 Dependency rules

1. `common` and `shared` never depend on a domain.
2. A domain may depend on `common`, `shared`, and **application interfaces** of another domain — never on another domain’s repositories or entities.
3. Cross-domain side effects use Spring application events. Example: `group` publishes `SubmissionSubmittedEvent`; `notification` listens after commit. `group` does not know `notification` exists.
4. `analytics` is read-only and may use dedicated projections or native queries; it never writes to other domains.
5. `exam` reads material content through a `MaterialContentPort` exposed by `resource`, not through `resource` repositories.
6. No circular dependencies. If two domains need each other, extract the shared concept or use an event.
7. These rules are enforced by ArchUnit tests in CI. `bootstrap` is a deliberate privileged exception for one-time demo seeding; production data must still use domain services.

Dependency direction:

```
common  <-  identity  <-  academic  <-  activity  <-  group  <-  evaluation
                                             \         \
                                              \         -> analytics (read-only)
                                               -> exam -> resource
notification  <- (events from all domains)
```

---

## 5. Key flows

### 5.1 Student submits a deliverable

```mermaid
sequenceDiagram
    autonumber
    participant D as JavaFX client
    participant C as SubmissionController
    participant S as SubmissionService
    participant F as StorageService
    participant DB as PostgreSQL
    participant E as Event publisher
    participant N as NotificationDispatcher
    participant W as WebSocket

    D->>C: POST /api/v1/tasks/{id}/submissions (multipart, JWT)
    C->>S: submit(taskId, file, note, principal)
    S->>S: authorize membership + validate state transition
    S->>F: store(file) -> storage_key
    S->>DB: insert submission_versions, update task_submissions, task.status=SUBMITTED
    S->>DB: insert activity_log, update project_groups.last_activity_at
    S->>E: publish SubmissionSubmittedEvent
    S-->>C: 200 OK (version 2)
    C-->>D: 200 OK
    E-->>N: after commit
    N->>DB: insert notifications (teacher, leader)
    N->>W: push JSON to /user/{id}/queue
    W-->>D: live notification
```

Important details:

- The file is written before the transaction commits; if the transaction rolls back, an orphan-cleanup job removes unreferenced files.
- Notifications are dispatched **after commit**, so a rolled-back submission never produces a notification.
- `@Version` on the submission prevents two reviewers from approving the same version concurrently; a conflict returns `409 CONFLICT`.
- The progress and risk numbers are recomputed on read from the current task rows, so there is no cache to invalidate.

### 5.2 Teacher opens the class heatmap

1. `GET /api/v1/projects/{activityId}/heatmap` with the teacher’s JWT.
2. `GroupAccessService.requireProject` + `requireManageProject` verify module ownership.
3. Four batched queries load groups, tasks, active members and recent activity logs for all groups at once.
4. `ProgressCalculator`, `GroupHealthAnalyzer` and `RiskPredictor` compute per-group values in memory.
5. The response contains milestone titles and one row per group with health severity, risk status and cells; the desktop renders the matrix.

No N+1: results are grouped by `group_id` in memory, and an integration test bounds the statement count for 8 groups × 6 milestones. At-risk lists and ranking remain on `TeacherWorkspaceService` (`/class-overview`, `/at-risk`, `/ranking`).

### 5.3 Grounded course answer

```mermaid
sequenceDiagram
    autonumber
    participant D as Desktop
    participant A as CourseAssistantService
    participant R as RetrievalService
    participant L as AiProvider (LLM)
    participant V as CitationValidator

    D->>A: POST /api/v1/materials/{id}/ask {question}
    A->>R: retrieve(question, materialVersion, topK=8)
    R-->>A: chunks with page numbers and scores
    alt no chunk above threshold
        A-->>D: 200 "The material does not cover this"
    else chunks found
        A->>L: answer(question, chunks)
        L-->>A: answer + cited pages
        A->>V: validate(citations, chunks)
        alt citation invalid
            A->>L: repair once with stricter instruction
            L-->>A: revised answer
            A->>V: validate again
        end
        A-->>D: answer + page references (or "not supported")
    end
```

---

## 6. Security architecture

### 6.1 Authentication

- `POST /api/v1/auth/login` returns a short-lived **access JWT** (15 min) and an opaque **refresh token** (7 days).
- Refresh tokens are random 256-bit values; only their SHA-256 hash is stored in `refresh_tokens`.
- Refresh rotates the token and revokes the previous one. Reuse of a revoked token revokes the whole token family.
- Access JWT claims: `sub` (user id), `school` (school id), `roles`, `iat`, `exp`, `jti`. Signed with HS256 using a secret of at least 256 bits from the environment.
- Passwords are hashed with BCrypt cost 12. Password reset is out of scope for V1.
- Logout revokes the current refresh token; the access token expires naturally.

### 6.2 Authorization

Three layers, all required:

1. **URL rules** in `SecurityConfig`: `/api/v1/auth/**`, `/api/v1/ping`, `/actuator/health` are public; everything else requires authentication.
2. **Method rules**: `@PreAuthorize("hasRole('TEACHER')")` on teacher use cases, `hasRole('ADMIN')` on structure management.
3. **Resource rules** in services: a student may only touch groups they belong to; a teacher may only touch modules they teach; `school_id` always comes from the authenticated principal, never from the request body.

The API denies by default: only `/api/v1/auth/**`, `/api/v1/ping` and health are public; every other request requires a JWT and unauthenticated calls return `401 Unauthorized` with an `ApiError` JSON body. The JWT filter, refresh rotation and resource-level ownership checks are implemented.

### 6.3 Transport and API hardening

- CSRF disabled: stateless API, JWT in the `Authorization` header, no cookies.
- CORS disabled: the desktop client is not a browser.
- Error responses never include stack traces or internal messages; `ApiError` has a stable `code` (`UNAUTHORIZED`, `ACCESS_DENIED`, `VALIDATION_FAILED`, `MALFORMED_REQUEST`, `INVALID_PARAMETER`, `MISSING_PARAMETER`, `METHOD_NOT_ALLOWED`, `NOT_FOUND`, `CONFLICT`, `INTERNAL_ERROR`), and Spring Security filter-chain `401`/`403` responses serialize `ApiError` directly via `AuthenticationEntryPoint` and `AccessDeniedHandler`.
- Input validation with Jakarta Bean Validation; JPA parameter binding only (no string-built SQL).
- Rate limiting on `/api/v1/auth/**` with an in-memory token bucket per IP + email. Single-instance only; documented limitation.
- Actuator exposes only `health`, `info`, `metrics`; health details are never shown.
- TLS is terminated by a reverse proxy in production; HSTS is enabled there.
- Logs never contain passwords, tokens, file contents or full request bodies.

### 6.4 File upload security

- Max 20 MB per file, 25 MB per request (configurable).
- Magic bytes checked for each allowlisted type (PDF, Office/ZIP, images), declared MIME allowlist, server-side content type.
- Storage key is a generated UUID path; the original filename is stored only as a display label.
- Path traversal impossible: the storage service resolves and normalizes paths under the configured root and rejects escapes.
- SHA-256 checksum stored for integrity; deduplication is not implemented.
- Optional antivirus scan is future work; the interface allows adding it.

### 6.5 Desktop client token handling

- The access token lives in memory only.
- The refresh token is kept in memory for the pilot; a later iteration stores it in the OS keychain.
- On restart, the user logs in again. This is an accepted limitation, not a hidden one.
- The client validates the TLS certificate in production; for local development it talks to `http://127.0.0.1`.

---

## 7. Persistence and transactions

| Concern | Decision |
| --- | --- |
| Schema ownership | Flyway only; `spring.jpa.hibernate.ddl-auto=validate` |
| Open Session in View | disabled (`open-in-view: false`); DTO mapping happens inside the transaction |
| Identifiers | UUID v4 generated by PostgreSQL |
| Optimistic locking | `@Version` on `project_groups`, `tasks`, `task_submissions`, `materials` |
| Fetching | explicit join fetch / `@EntityGraph` for aggregates; `default_batch_fetch_size=50` |
| Dashboards | projection queries returning flat rows, grouped in memory |
| Transactions | one per use case; no file IO or LLM calls inside a DB transaction |
| Conflict handling | `ObjectOptimisticLockingFailureException` → `409 CONFLICT` with a retry hint |
| Migrations at startup | Flyway takes a lock; safe for a single instance, and for several instances starting together |

Rules of thumb:

- Repositories are never called from controllers.
- Entities never leave the application layer; API responses are DTOs.
- Lazy associations are not serialized; Jackson never sees an entity.
- Read-heavy dashboards use projections, not entity graphs, to avoid loading the world.

---

## 8. API conventions

| Topic | Convention |
| --- | --- |
| Base path | `/api/v1` |
| Format | JSON, camelCase, ISO-8601 UTC timestamps |
| Errors | `ApiError { code, message, details[], timestamp }` with stable codes (`VALIDATION_FAILED`, `NOT_FOUND`, `CONFLICT`, `ACCESS_DENIED`, `INTERNAL_ERROR`) |
| Pagination | `?page=0&size=20&sort=dueAt,asc`; `size` capped at 100; `PageResponse<T>` |
| Filtering | explicit query parameters (`moduleId`, `type`, `status`, `from`, `to`, `q`) |
| Validation | Bean Validation; 400 with per-field `details` |
| Optimistic concurrency | DTOs carry `version`; stale writes return 409 |
| File download | `GET /api/v1/activities/{activityId}/attachments/{attachmentId}` authorized per resource, streamed with `Content-Disposition` |
| WebSocket | `/ws/notifications`, JSON text frames, JWT in the handshake header |
| OpenAPI | springdoc-openapi generated from controllers (planned; not required for the MVP) |

Versioning strategy: URL major version, additive changes within a version. Breaking changes require `/api/v2` and a deprecation window.

---

## 9. Real-time notifications

- Raw WebSocket, not STOMP: the JavaFX client uses `java.net.http.WebSocket` with no extra client library.
- Handshake: `GET /ws/notifications` with `Authorization: Bearer <access token>`; the server validates the JWT before upgrading.
- Registry: `userId -> Set<WebSocketSession>`, one user may have several devices.
- Frame format:

```json
{
  "id": "uuid",
  "type": "DEADLINE_SOON",
  "title": "Java project deadline in 48 hours",
  "body": "Two tasks are still open.",
  "payload": { "activityId": "uuid", "groupId": "uuid" },
  "createdAt": "2026-11-22T10:15:30Z"
}
```

- Heartbeat every 25 seconds; dead sessions are closed and removed.
- Notifications are persisted first, then pushed. If the user is offline, the desktop fetches unread notifications on reconnect.
- Quiet hours and muted types are applied by the notification engine **before** persistence, so the inbox is already filtered.
- Single-instance registry. Horizontal scaling would need a shared pub/sub (Redis is explicitly out of scope).

---

## 10. AI and retrieval

M6 implements the pure-Java path: PDFBox extraction, `material_chunks`, TF-IDF ranking, template quiz generation and extractive grounded answers with citation validation. The LLM path in this section remains a target design.

### 10.1 Provider abstraction

```java
public interface AiProvider {
    List<GeneratedQuestion> generateQuestions(QuestionGenerationSpec spec, List<MaterialChunk> chunks);
    Optional<GroundedAnswer> answer(String question, List<MaterialChunk> chunks);
    List<String> extractConcepts(String text);
}
```

| Implementation | Used for | Network |
| --- | --- | --- |
| `TfIdfIndex` + `QuizGenerator` | keyword extraction, TF-IDF chunk ranking, template quizzes, true/false and short-answer generation | no |
| `CourseAssistantService` | extractive grounded answers with page citations | no |

The optional `LlmAiProvider` from the target design is not implemented; generated answers stay inside the retrieved material and fail closed.

M6 uses the pure-Java path only. A future LLM implementation can be added behind `AiProvider` without changing the APIs.

### 10.2 Ingestion pipeline

1. Validate and store the PDF.
2. PDFBox extracts text **page by page**; page numbers are preserved.
3. Split into chunks of ~800–1200 characters with ~150 characters of overlap, never crossing a page boundary.
4. Persist `material_chunks` rows (page number, ordinal, content).
5. Build an in-memory TF-IDF index for the material version (lazy on first use, evicted on new version).
6. `retrieve(question, topK=8)` ranks chunks by cosine similarity; a minimum score threshold rejects off-topic questions.

### 10.3 Grounding and citation validation

- The prompt includes only retrieved chunks, each labeled with its page number.
- The model must answer from those chunks and cite pages.
- `CitationValidator` checks:
  1. every cited page exists in the retrieved set;
  2. every quoted span appears (normalized whitespace, case-insensitive) in a retrieved chunk;
  3. at least one citation is present for a factual answer.
- On failure: one repair attempt with a stricter instruction; if it still fails, return “the material does not support this answer”.
- This is what separates the assistant from a generic chatbot.

### 10.4 Cost and latency

- Quiz generation is synchronous with a timeout; results are persisted so repeat views are free.
- LLM calls are never inside a DB transaction.
- Failures fall back to the TF-IDF provider for quizzes; the grounded assistant fails closed.

---

## 11. Algorithms and where they live

| Algorithm | Class | Inputs | Output |
| --- | --- | --- | --- |
| Weighted progress | `group.application.ProgressCalculator` | task weights, status, `progress_percent` | student / submitted / approved progress |
| Verified contribution | `group.domain.ContributionCalculator` | approved effort, deliverables, peer and teacher scores | per-member contribution |
| Group health | `group.domain.GroupHealthAnalyzer` | overdue, blocked, inactive, imbalance, deadline | flags + severity |
| Risk prediction | `group.domain.RiskPredictor` | remaining effort, 7-day velocity, deadline | projected finish + `ON_TRACK` / `AT_RISK` / `BEHIND` |
| Workload | `activity.application.WorkloadCalculator` | remaining hours, due dates, daily capacity | total hours + daily plan |
| Scheduler | `activity.application.StudyScheduler` (M7) | priority scores, capacity, deadlines | feasible weekly plan + collisions |
| SM-2 | `exam.domain.Sm2Scheduler` | quality 0–5, ease, interval, repetitions | next interval + due date |
| Readiness | `exam.domain.ReadinessCalculator` | quiz, coverage, recency, exercises, revision | 0–100 estimate + weak topics |
| TF-IDF retrieval | `exam.domain.TfIdfIndex` | chunks, question | ranked chunks |

All algorithms are pure functions/classes with an injected `Clock` where time matters, so they are unit-testable without Spring or a database. Contribution weights are injected from `app.contribution.*`, not hard-coded. Formulas are documented in `docs/database-schema.md` §6.

---

## 12. Concurrency and consistency

- **Optimistic locking** on group-scoped aggregates: two leaders editing the same task produce one success and one `409`, never a lost update.
- **Unique constraints** are the last line of defense: one active leader per group, unique invite code, one peer review per pair, one submission per task.
- **State machines** reject invalid transitions in the service (`CHANGES_REQUESTED → APPROVED` is invalid; it must go through `RESUBMITTED`).
- **Idempotency**: file uploads are deduplicated by SHA-256; submission creation is naturally protected by the unique task constraint.
- **Transactions** are short. External calls (LLM, Git) happen outside them; results are persisted afterwards.
- **Notifications** are emitted after commit via `@TransactionalEventListener(AFTER_COMMIT)`.
- **Scheduled jobs** (deadline scan, review reminders, orphan-file cleanup) use ShedLock-style locking if the app ever runs multiple instances; single instance for the pilot.

---

## 13. Observability

| Signal | Implementation |
| --- | --- |
| Health | `/actuator/health` with DB indicator; liveness and readiness groups |
| Metrics | Micrometer: HTTP latency, request counts, submission counts, LLM latency and failures, notification deliveries |
| Logs | SLF4J; ECS JSON format in production (`logging.structured.format.console=ecs`) |
| Request correlation | `X-Request-Id` filter, propagated into MDC and error responses |
| Audit | `audit_logs` for security-relevant actions; `activity_logs` for project history |
| Alerts (future) | healthcheck failures, 5xx rate, LLM error rate |

No tracing backend in V1 (no Zipkin/Jaeger) to keep the deployment small.

---

## 14. Testing strategy

| Level | Tools | What is covered |
| --- | --- | --- |
| Unit | JUnit 5, AssertJ, Mockito | progress, contribution, risk, scheduler, SM-2, readiness, citation validator; fixed `Clock` |
| Slice | `@WebMvcTest`, `@DataJpaTest` | controllers, validation, repositories, JSON contracts |
| Integration | `@SpringBootTest` + Testcontainers PostgreSQL | real Flyway migrations, transactions, security filters |
| Security | MockMvc + `spring-security-test` | role matrix, ownership, cross-tenant access, anonymous rejection |
| Concurrency | two threads + `@Version` | one update wins, the other gets `409` |
| Architecture | ArchUnit | package dependency rules |
| End-to-end | `DemoPathIntegrationTest` + `docs/demo/demo-script.md` | login → project → group → task → submission → review → notification, with seeded demo data |

Coverage gate: bundle line ≥ 75% and branch ≥ 50%, enforced by JaCoCo in `mvn verify`. The scaffold already has an integration test that starts PostgreSQL with Testcontainers and verifies the public ping plus anonymous rejection.

---

## 15. Deployment

### 15.1 Compose topology

| Service | Image | Ports | Volumes | Healthcheck |
| --- | --- | --- | --- | --- |
| `db` | `postgres:16-alpine` | internal only | `pgdata:/var/lib/postgresql/data` | `pg_isready` |
| `backend` | `uniflow-backend:optimized` | `127.0.0.1:8090 -> 8080` | `uploads:/app/uploads` | `wget /actuator/health` |

The host port is `8090` because `8080` is already used on this machine; change `BACKEND_PORT` in `.env` to move it.

Commands:

```bash
cp .env.example .env          # set a real password
docker compose up -d --build
curl http://127.0.0.1:8090/api/v1/ping
docker compose logs -f backend
mvn -pl desktop -am javafx:run  # JavaFX stays outside Docker
```

Local backend debugging: the database port is intentionally not published. Add `ports: ["127.0.0.1:5432:5432"]` to the `db` service for development (never in production), export `DB_PASSWORD` from `.env`, then run `mvn -pl backend -am spring-boot:run`. The `.env` file is gitignored; changing the password after the `pgdata` volume exists requires `ALTER ROLE` or recreating the volume.

### 15.2 Docker image comparison (measured on this machine)

Build date: 2026-11-22. Docker 29.9.2, Compose v5.6.1, containerd image store.

> The traditional single-stage variant was built only to establish the baseline; its Dockerfile was removed after measurement because it is not used. The numbers below are kept as the evaluation record. Current files: `Dockerfile` (optimized) and `docker/Dockerfile.distroless`.

| Variant | Runtime base | Reported size | Unique app layers | Compressed transfer* | Runs as | Shell in image |
| --- | --- | --- | --- | --- | --- | --- |
| Traditional (single-stage, JDK) | `eclipse-temurin:21-jdk` | **863 MB** | 116.3 MB | **270.4 MiB** | root | yes |
| Optimized (multi-stage, JRE, Alpine) | `eclipse-temurin:21-jre-alpine` | **412 MB** | 117.0 MB | **124.1 MiB** | `uniflow` (10001) | yes (BusyBox) |
| Distroless (hardened) | `distroless/java21-debian12:nonroot` | **378 MB** | 117.0 MB | **111.2 MiB** | `nonroot` (65532) | no |

\* `docker save <image> | gzip -1 | wc -c`, a proxy for registry pull size. Reproduce both current rows with `bash scripts/measure-images.sh`; the traditional row is historical because its Dockerfile was removed.

| Comparison | Reported size | Compressed transfer |
| --- | --- | --- |
| Optimized vs traditional | **−52%** (863 → 412 MB) | **−54%** (270.4 → 124.1 MiB) |
| Distroless vs traditional | **−56%** (863 → 378 MB) | **−59%** (270.4 → 111.2 MiB) |
| Distroless vs optimized | −8% (412 → 378 MB) | −10% (124.1 → 111.2 MiB) |

The application payload is essentially identical in all three (~117 MB unique layers). The difference comes from the runtime base:

| Base image | Size |
| --- | --- |
| `eclipse-temurin:21-jdk` | 752 MB |
| `eclipse-temurin:21-jre-alpine` | 296 MB |
| `gcr.io/distroless/java21-debian12:nonroot` | 261 MB |

**Why the optimized image is still 412 MB and not ~180 MB:** the Spring Boot dependency layer is ~62 MB, and the Alpine JRE base is ~296 MB as reported by Docker. The traditional image pays for a full JDK (~752 MB) plus the same application payload.

### 15.3 Build caching (measured)

| Scenario | Time |
| --- | --- |
| Optimized cold build (base image + dependencies downloaded) | 4m 38s |
| Optimized no-op rebuild (full cache) | 0.9s |
| Optimized rebuild after a one-line source change | 8.5s |
| Traditional cold build (single `COPY . .`, no cache mount; variant removed) | 1m 36s |

Why the warm rebuild is fast:

- POMs are copied before sources, so dependency resolution is a separate cached layer.
- BuildKit cache mount (`--mount=type=cache,target=/root/.m2`) keeps the Maven repository across builds.
- The Spring Boot layered jar (`dependencies`, `spring-boot-loader`, `snapshot-dependencies`, `application`) means a code-only change replaces only the small `application` layer.
- The traditional baseline (removed) copied everything at once, so any source change invalidated the whole build and re-downloaded dependencies inside the image.

### 15.4 Security hardening applied

| Control | Traditional (baseline, removed) | Optimized | Distroless |
| --- | --- | --- | --- |
| Non-root user | no | yes (10001) | yes (65532) |
| JRE instead of JDK | no | yes | yes |
| Minimal base | no | Alpine | distroless (no shell, no package manager) |
| Container healthcheck | no | yes | no (no shell; compose would need an external probe) |
| Read-only root filesystem | no | yes (Compose) | yes (Compose) |
| `cap_drop: ALL` | no | yes (Compose) | yes (Compose) |
| `no-new-privileges` | no | yes | yes |
| Layered jar for caching | no | yes | yes |
| Attack surface | large (JDK, shell, package manager) | small | smallest |

Recommended default: **optimized**. Use **distroless** when maximum hardening matters more than in-container debugging and healthchecks.

### 15.5 Production notes

- `.env` is development-only and gitignored. Production uses Docker secrets or the orchestrator’s secret store.
- `pgdata` and `uploads` are stateful; use `bash scripts/backup.sh` and `bash scripts/restore.sh`, documented in [docs/backup-restore.md](backup-restore.md).
- Flyway runs at startup. For multiple instances, keep it as-is (Flyway locks) or move migrations to a dedicated job.
- The Compose file publishes only the backend, bound to localhost. Put a TLS reverse proxy in front for real deployments.
- Images are built with `-Dmaven.test.skip=true`; tests run in CI, not in the image build.

---

## 16. Architecture decision records

| # | Decision | Why | Trade-off |
| --- | --- | --- | --- |
| 1 | Modular monolith | One deployable, simple debugging, matches the course scope | No independent scaling per domain |
| 2 | REST + JavaFX desktop | Full-Java UI, clean separation from the server | No browser access without a future web client |
| 3 | Shared DTO module | One contract for backend and desktop, compile-time safety | DTO changes require rebuilding both modules |
| 4 | Stateless JWT + rotating refresh tokens | No server session, works for desktop and future web | Revocation requires a token table |
| 5 | Flyway owns the schema | Reproducible, reviewable migrations | Must write SQL, no automatic DDL |
| 6 | UUID primary keys | Safe in URLs, no enumeration, client-side generation possible | Slightly larger indexes than bigint |
| 7 | Local storage behind `StorageService` | No MinIO/S3 setup, matches the constraints | Not shared across instances |
| 8 | AI behind `AiProvider` | Offline demo with pure Java, optional LLM quality | Two code paths to test |
| 9 | Raw WebSocket + JSON | No STOMP client dependency in JavaFX | Must implement heartbeat/reconnect |
| 10 | Spring events for cross-domain side effects | Keeps domains decoupled, after-commit semantics | Harder to trace than direct calls |
| 11 | Multi-stage Alpine JRE image | 52% smaller, non-root, healthcheck | Alpine musl differences (none observed here) |
| 12 | Testcontainers PostgreSQL | Tests run against the real database | Docker required in CI |

---

## 17. Known trade-offs and future work

- **Horizontal scaling:** in-memory rate limiting and WebSocket sessions are single-instance. A future version needs Redis or a message broker, which the specification deliberately excludes.
- **Object storage:** local files are not shared across instances. `StorageService` allows adding S3/MinIO later without touching business code.
- **Full-text search:** the planner search uses `ILIKE`/`pg_trgm`; a dedicated search engine is unnecessary at this scale.
- **Desktop packaging:** `javafx:run` is fine for development; `jpackage` native installers are a later polish item.
- **Password reset and email delivery:** out of scope; notifications are in-app + WebSocket.
- **Git tracking:** optional JGit integration, behind a feature flag, only if the teacher values fairness over the other wow features.
- **Observability:** no tracing backend; metrics and structured logs are enough for the pilot.
