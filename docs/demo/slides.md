# Demo slides outline

Use the five-minute script in [demo-script.md](demo-script.md). Each slide below has a speaker point and the evidence to show.

## Slide 1 — Problem

Academic work is split across modules, chats and file stores. Students need a ranked today-plan; teachers need early warning.

## Slide 2 — Product

Student workspace, group intelligence, teacher workspace, Exam Coach, notifications. Show the live Dashboard tab from the desktop client.

## Slide 3 — Architecture

JavaFX → REST/WebSocket → Spring Boot modular monolith → PostgreSQL + local storage + pure-Java TF-IDF. Mention `shared` DTOs and ArchUnit boundaries.

## Slide 4 — Demo dataset

2026–2027 / semester 5 / four modules / eight groups / 24 users / weighted tasks and submissions. Demo accounts and 21 h workload scenario.

## Slide 5 — Algorithms under test

| Algorithm | Unit test | What it proves |
| --- | --- | --- |
| Weighted progress | `ProgressCalculatorTest` | status-aware progress and 65% scenario |
| Contribution | `ContributionCalculatorTest` | effort weights and caps |
| Risk | `RiskPredictorTest` | projected finish and ON_TRACK/AT_RISK/BEHIND |
| Health | `GroupHealthAnalyzerTest` | overdue, blocked, inactive, imbalance, deadline |
| Workload | `WorkloadCalculatorTest` | priority and 21 h recommendation |
| Scheduler | `StudySchedulerTest` | capacity never exceeded, collisions reported |
| TF-IDF | `TfIdfIndexTest` | cosine ranking and keywords |
| Quiz generation | `QuizGeneratorTest` | grounded question drafts |
| Grading | `AnswerGraderTest` | strict true/false and short answers |
| SM-2 | `Sm2SchedulerTest` | interval and easiness updates |
| Readiness | `ReadinessCalculatorTest` | weighted exam readiness |
| Citation validation | `CitationValidatorTest` | fail-closed page citations |
| Quiet hours | `QuietHoursPolicyTest` | same-day, overnight, boundary cases |
| Dedup/release | `NotificationDispatcherTest` | muted types, duplicates, deferred push |

## Slide 6 — Package structure

```
com.uniflow
├── backend
│   ├── bootstrap       default and demo seeding
│   ├── api             REST controllers
│   ├── config          security, WebSocket, scheduling, rate limits
│   ├── identity        users, roles, JWT
│   ├── academic        schools → years → semesters → modules
│   ├── activity        planner, workload, scheduler, calendar
│   ├── group           groups, tasks, progress, intelligence
│   ├── evaluation      grades, peer reviews, submissions review
│   ├── notification    dispatcher, preferences, WebSocket
│   ├── resource        PDF materials and chunks
│   ├── exam            quizzes, mastery, review cards, readiness
│   ├── audit           append-only security log
│   └── common          events, ports, storage, security, errors
├── shared              DTO records
└── desktop             JavaFX client
```

## Slide 7 — Quality gates

`mvn -B -ntp verify`: 136 tests, ArchUnit boundaries, Testcontainers PostgreSQL, JaCoCo 75% line / 50% branch. Demo path covered by `DemoPathIntegrationTest`.

## Slide 8 — Deployment

Three commands from a fresh clone, optimized and distroless images, non-root runtime, read-only rootfs, Compose healthchecks, backup/restore scripts.

## Recording note

Record the desktop at 1280×720 while following `demo-script.md`; keep each scene 40–60 seconds and capture the browser-free flow. The script is the canonical narration for the five-minute recording.
