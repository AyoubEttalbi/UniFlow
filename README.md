# UniFlow

**Intelligent Academic Command Center** — a full-Java platform that tells students what to work on today, tells teachers which groups are in trouble before the deadline, and helps students prepare for exams from their own course PDFs.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)
![JavaFX](https://img.shields.io/badge/JavaFX-21-purple)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)

> **Status:** milestones M0–M8 code and docs complete — runnable scaffold, Docker environment, JWT authentication, academic structure, activities, planner, groups, submissions, review, teacher workspace, group intelligence, Exam Coach, smart scheduler, notification engine, WebSocket, hardening, demo seed, E2E smoke test and delivery docs. The video recording is recorded from `docs/demo/demo-script.md` before submission.

---

## What UniFlow does

Academic work is fragmented across modules, WhatsApp groups, Moodle and classroom announcements. UniFlow is built around the academic structure and automated decisions, not around a to-do list.

- **Student workspace** — every module, course, TD, TP, project and exam in one dashboard, with deadlines, workload totals, a smart weekly plan and calendar export.
- **Group intelligence** — weighted progress, effort-weighted verified contribution, health flags with plain-language explanations, pace-based risk prediction and a class heatmap.
- **Teacher workspace** — class overview, at-risk list, inactive-student detection, submission review with versions and feedback history, and the groups × milestones heatmap.
- **Exam Coach** — upload course PDFs, extract page-aware text, generate TF-IDF-grounded quizzes, review with SM-2 spaced repetition, track concept mastery and estimate exam readiness.
- **Notifications** — filtered inbox with quiet hours, muted types, dedup, deadline scan, deferred release, and raw WebSocket push with desktop reconnect.

The complete specification is in the root `UniFlow – Intelligent Academic Command Center.md` file.

---

## Architecture at a glance

```
JavaFX desktop (outside Docker)
        │  REST /api/v1  +  WebSocket /ws/notifications
        ▼
Spring Boot 3.5 modular monolith (Java 21)
        │
        ├── PostgreSQL 16          (Flyway migrations)
        ├── local file storage     (StorageService)
        └── pure-Java TF-IDF       (page citations)
```

- **Modular monolith:** one deployable backend with implemented domains `identity`, `academic`, `activity`, `group`, `evaluation`, `notification`, `resource` and `exam`; `analytics` remains a future refactor.
- **Desktop client:** JavaFX 21, kept outside Docker and talking to the API over HTTP.
- **Shared contracts:** the `shared` Maven module holds the DTOs used by both sides.
- **Retrieval:** pure-Java TF-IDF over page-aware chunks; grounded answers are extractive and fail closed.
- **Swappable storage:** local filesystem behind `StorageService`.

See [docs/architecture.md](docs/architecture.md) for the full design, security model, algorithms and ADRs.

---

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Java 21 |
| PDF processing | Apache PDFBox 3 |
| Backend | Spring Boot 3.5, Spring Web, Spring Security, Spring Data JPA |
| Database | PostgreSQL 16, Flyway |
| Desktop | JavaFX 21, Jackson |
| Real-time | WebSocket |
| Retrieval | pure-Java TF-IDF with page citations |
| Build | Maven (multi-module) |
| Deployment | Docker, Docker Compose |
| Testing | JUnit 5, Mockito, Testcontainers |

---

## Repository layout

```
.
├── pom.xml                  Maven parent
├── shared/                  DTO contracts shared by backend and desktop
├── backend/                 Spring Boot application
├── desktop/                 JavaFX client
├── docs/
│   ├── architecture.md
│   ├── database-schema.md
│   └── plan.md
├── Dockerfile               optimized multi-stage image
├── docker/
│   └── Dockerfile.distroless
├── compose.yaml             PostgreSQL + backend
├── .env.example
└── UniFlow – Intelligent Academic Command Center.md
```

---

## Quick start

### Prerequisites

- Java 21
- Maven 3.8.7+
- Docker with Compose v2

### Run the backend and database

```bash
cp .env.example .env
docker compose up -d --build
curl http://127.0.0.1:8090/api/v1/ping
```

`.env.example` ships demo-safe local values and enables `APP_DEMO_ENABLED=true`; the seeder creates the demo dataset on first boot. For any non-local use, set `APP_DEMO_ENABLED=false` and change `POSTGRES_PASSWORD`, `JWT_SECRET`, `BOOTSTRAP_ADMIN_PASSWORD` and `DEMO_SEED_PASSWORD`.

The API is published on `127.0.0.1:8090` because `8080` is commonly occupied; change `BACKEND_PORT` in `.env` to move it. PostgreSQL is internal to the Compose network and its data lives in the `pgdata` volume.

### Run the JavaFX desktop

```bash
bash scripts/run-desktop.sh
```

The desktop defaults to `http://localhost:8090`; override it with `-Duniflow.api.base=http://host:port`. `scripts/run-desktop.sh` installs `shared` locally, then launches the JavaFX module.

### Demo accounts

| Role | Email | Password |
| --- | --- | --- |
| Administrator | `admin@uniflow.edu` | `Admin1234!` |
| Teacher | `demo.teacher@uniflow.edu` | `Demo1234!` |
| Teacher | `demo.teacher2@uniflow.edu` | `Demo1234!` |
| Student | `demo.student01@uniflow.edu` … `demo.student24@uniflow.edu` | `Demo1234!` |

`demo.student01` sees the 21-hour workload example; `demo.teacher` sees eight demo groups and four milestones. See [docs/demo/demo-script.md](docs/demo/demo-script.md) for the five-minute walkthrough.

### Stop

```bash
docker compose down            # keep the database volume
docker compose down -v         # also delete data
```

### Tests

```bash
mvn -B -ntp verify
```

Tests use Testcontainers, so Docker must be running. `verify` runs unit tests, integration tests, ArchUnit dependency rules and JaCoCo coverage checks; CI runs the same command.

---

## Docker images

| Variant | Reported size | Compressed transfer | Runtime user |
| --- | ---: | ---: | --- |
| Optimized (multi-stage, JRE Alpine) | 412 MB | 124 MiB | `uniflow` (uid 10001) |
| Distroless (hardened) | 378 MB | 111 MiB | `nonroot` (uid 65532) |

The optimized image is the default. It uses a multi-stage build, a JRE instead of a JDK, a non-root user, a layered Spring Boot jar and a BuildKit Maven cache. The Compose service also runs with a read-only root filesystem, `cap_drop: ALL`, `no-new-privileges` and a `tmpfs` for `/tmp`.

A traditional single-stage JDK image was measured at 863 MB / 270 MiB and removed after the comparison; the results are recorded in [docs/architecture.md](docs/architecture.md#152-docker-image-comparison-measured-on-this-machine). Reproduce the two current rows with `bash scripts/measure-images.sh`.

---

## Documentation

| Document | Contents |
| --- | --- |
| [docs/database-schema.md](docs/database-schema.md) | 37-table target schema (all 37 tables migrated in M0–M7), ERDs, indexes, constraints, formulas, migration strategy |
| [docs/architecture.md](docs/architecture.md) | Module design, dependency rules, security, API conventions, WebSocket, AI retrieval, algorithms, Docker report, ADRs |
| [docs/plan.md](docs/plan.md) | M0–M8 roadmap, acceptance criteria, test plan, risk register |
| [docs/demo/demo-script.md](docs/demo/demo-script.md) | Five-minute demo script and seeded accounts |
| [docs/demo/slides.md](docs/demo/slides.md) | Presentation outline with algorithm tests and package structure |
| [docs/pilot-checklist.md](docs/pilot-checklist.md) | Pilot session checklist and feedback prompts |
| [docs/backup-restore.md](docs/backup-restore.md) | `pg_dump`/`pg_restore` and uploads-volume procedures |

---

## Roadmap

- **M0 — Foundation (done):** Maven multi-module scaffold, Spring Boot + JavaFX, Docker Compose, design docs.
- **M1 — Identity and academic structure (done):** users, roles, JWT, schools → years → semesters → modules → enrollments.
- **M2 — Activities and planner (done):** deadlines, dashboard, calendar, `.ics`, workload, attachments, notifications.
- **M3 — Groups and tasks (done):** invite codes, task board, weighted progress, activity log.
- **M4 — Teacher workspace (done):** submissions, versions, review workflow, grades, peer reviews, class overview, announcements.
- **M5 — Group intelligence (done):** contribution, health, risk prediction, heatmap, anonymized peer reviews.
- **M6 — Exam Coach (done):** PDF ingestion, TF-IDF quizzes, SM-2, mastery, readiness, grounded assistant.
- **M7 — Smart features (done):** deadline scan, quiet hours, muted types, dedup, raw WebSocket push, smart scheduler, rate limiting, upload hardening, audit logs, permission sweep.
- **M8 — Testing and delivery (code/docs done):** demo seed, E2E smoke test, Docker/backup scripts, demo script, slides outline and pilot checklist; attach the recorded demo before submission.

The detailed plan, cut list and definition of done are in [docs/plan.md](docs/plan.md).

---

## Notes

- `.env` is gitignored; only `.env.example` is committed.
- The JavaFX client is intentionally not containerized.
- The database schema is owned by Flyway; Hibernate runs in `validate` mode.
- The API is deny-by-default: `/api/v1/auth/**`, `/api/v1/ping` and the health endpoint are public; everything else requires a JWT.
