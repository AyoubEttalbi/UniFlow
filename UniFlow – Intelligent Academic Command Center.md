# UniFlow – Intelligent Academic Command Center

*Never lose track of your academic life again.*

Full Java project · Spring Boot · PostgreSQL · Final merged specification

## 1. The problem

Academic work is fragmented. Each module has courses, TDs, TPs and projects. They are announced in class, WhatsApp groups or Moodle, with different deadlines. As a result:

- Students forget what they must submit and when.
- Group projects become disorganized.
- Nobody knows the real progress of a group, or who really contributed.
- Teachers cannot monitor every group and discover problems at the final presentation.
- Students do not know whether they are ready for an exam.

**Pitch (one sentence):** UniFlow tells students what to work on today, tells teachers which groups are in trouble before the deadline, and tells everyone who really contributed, then helps students prepare for exams from their own course PDFs.

UniFlow is not a to-do list. It is built around business processes and automated decisions: weighted progress, scheduling, risk detection, spaced repetition and submission workflows.

## 2. Key decisions

| Question | Decision |
| --- | --- |
| Who creates modules, projects, TPs, courses? | Teachers and admins. Teachers manage their own modules; admins manage the academic structure. |
| One school or several? | Launch with one school, but put a `school_id` on the main tables from day one so multi-school is possible later. |
| Language and stack | Full Java: Spring Boot backend, Thymeleaf or JavaFX front end, PostgreSQL. No Python, React, Redis or MinIO. |
| Architecture | Modular monolith (one Spring Boot app, one package per domain). No microservices. |
| AI | Behind an `AiProvider` interface with two implementations: pure Java (TF-IDF keyword extraction and question templates) and an external LLM API. Quizzes, flashcards and keyword extraction work in pure Java; the grounded course assistant also needs the retrieval pipeline of section 8 and an LLM API. The provider can be swapped without touching business logic. |
| Notifications and files | WebSocket for live notifications; local file storage behind a `StorageService` interface. |

## 3. Academic structure

Everything follows the real structure of university studies:

`School → Academic Year (2026–2027) → Semester (S5) → Module (Java Advanced, AI, Database Systems, Networks) → Activities: Courses, TDs, TPs, Projects, Exams`

When a teacher creates a Java project, it automatically belongs to 2026–2027 → Semester 5 → Java Advanced → Projects, and enrolled students see it immediately. A project group belongs to a specific project activity (not just the module), so one module can have several projects with different groups and deadlines. A module has a teacher and many enrolled students.

**Roles:** Admin, Teacher, Student (role-based access with Spring Security and JWT).

## 4. The three experiences

1. **Student workspace:** organize and manage academic life.
2. **Teacher workspace:** monitor students and evaluate work.
3. **Intelligent study assistant:** prepare for exams using the real course materials.

## 5. System A – Academic Planner (student)

- All modules in one dashboard; all projects, TPs, TDs, courses and exams.
- Calendar with deadlines; daily and weekly task planner; priority management.
- Search across all academic activities; filters by module, type, status and deadline.
- Notifications before deadlines.
- Export of deadlines to `.ics` (Google Calendar).
- **Automatic workload management:** each activity has an estimated effort and the app totals the remaining work.

Example: Java project (5 days, 12 h) + AI TP (2 days, 3 h) + Network TD (tomorrow, 2 h) + Database revision (4 days, 4 h) = **21 h remaining, high workload**. Recommended today: about 4 h, in order: finish the Network TD, start the AI TP, work on the Java project.

- **Smart Academic Scheduler:** uses available time, deadlines and estimated durations to generate an achievable weekly plan. Priority score = weight × urgency ÷ remaining effort. It also detects deadline collisions (for example: week 12 has 3 TPs and 1 project due).

## 6. System B – Group Project Management (core investment)

**Group features**

- Create a group for a specific project, or join one with an invite code.
- Group leader role.
- Teacher can create groups, or allow students to form their own (a setting per project).
- Assign tasks to individual members, with deadlines, weights and estimated effort.
- Upload documents and deliverables; comments and discussions on tasks.
- Project history (activity log).
- Task states: pending, in progress, completed, submitted, approved. Progress is tracked at three levels: done by student, submitted for review, approved by teacher.

**Weighted progress.** Progress is not a simple count of completed tasks: P = sum of (weight × completion factor). Example: Database design 20% (done = 1), Backend 40% (50% done = 0.5), Frontend 25% (done = 1), Testing 15% (pending = 0). P = 20 + 20 + 25 + 0 = **65%**.

**Verified contribution (not just task completion).** A student could create many easy tasks to inflate their percentage, so contribution combines: tasks assigned, task complexity / estimated effort, tasks completed and accepted, submitted deliverables, teacher evaluations and peer feedback. Suggested starting weights (tunable): 50% accepted effort-weighted tasks, 20% deliverables, 15% peer review, 15% teacher evaluation. The system distinguishes task completion from verified contribution.

**Optional Git tracking (JGit).** Link the group's repository to show real commits per member, for example: group is 80% done but one member did 5% of the work.

**Group health indicator.** Automatic detection of: one member with too many tasks, one member who completed nothing or has not updated tasks for several days, project behind schedule, blocked tasks (for example one task blocking the final submission), overdue tasks, deadline approaching with incomplete work. Output example: *Project needs attention – two tasks are overdue; one task blocks the final submission; one member inactive for five days.*

**Risk prediction.** Projected finish date = today + remaining effort ÷ team velocity (approved effort per day over the last 7 days). Example: at this pace the group finishes 4 days after the deadline. Groups are classified as On track, At risk or Behind.

## 7. System C – Teacher Workspace

Teachers get a monitoring and evaluation environment, not just CRUD.

1. Create academic modules.
2. Add projects, TPs, TDs and courses.
3. Define deadlines and submission requirements.
4. Create groups or let students form them.
5. Monitor group progress.
6. Identify inactive students (dedicated report: no activity for N days).
7. Review submissions.
8. Give feedback and grades.
9. Compare project progress across groups (ranking view for one project).
10. Send announcements.

**Class overview.** One table for all groups of a project (for example Group 01: 90% on track, Group 03: 35% at risk, Group 04: 20% behind) plus a **heatmap** of groups × milestones colored by progress, and an at-risk list. Clicking a group shows completed and remaining tasks, member contributions, last activity, submitted documents and teacher comments, so teachers intervene before the deadline.

**Submission and review workflow (state machine):** DRAFT → SUBMITTED → UNDER\_REVIEW → CHANGES\_REQUESTED → RESUBMITTED → APPROVED. Every submission keeps its versions and the full feedback history. Teachers can comment or annotate and grade.

## 8. System D – Intelligent Exam Preparation (Exam Coach)

Built on the real materials, not a generic chatbot.

1. **Course assistant.** Students upload course PDFs (Apache PDFBox extracts text). The assistant can explain a chapter simply, give an example, explain the difference between two concepts, summarize a section and generate exercises. Answers are grounded in the uploaded course with a page or section reference; if the material does not support the answer, it says so. This needs a real retrieval pipeline: split the extracted text into chunks that keep their page numbers, index them, retrieve the best chunks for each question, send only those chunks to the LLM with an instruction to answer from them, and check that every cited page exists in the retrieved chunks. A TF-IDF fallback can rank chunks and drive quizzes, but it cannot write explanations.
2. **Automatic quiz generation** from a PDF: multiple choice, true/false, short answer and practical exercises. Example: What is the main purpose of the `synchronized` keyword? (correct: control concurrent access to shared resources).
3. **Spaced repetition (SM-2, the Anki algorithm).** Each flashcard or question has an ease factor and an interval; after each answer (quality 0–5) the next review date is recalculated, and the app shows what to review today.
4. **Adaptive revision / mastery per concept.** Performance is tracked per concept (for example Java OOP 90%, Collections 80%, Multithreading 35%, JDBC 65%) and exercises target the weakest concepts.
5. **Exam readiness score per module and per chapter.** Inputs: quiz performance, exercise completion, topic coverage, recent performance and revision activity. Suggested starting weights (tunable): 35% quiz performance, 20% coverage, 20% recency, 15% exercises, 10% revision activity. It also uses the exam date and weak spots to suggest what to study first. Example: Java Advanced 72%, good progress, needs more practice in multithreading. It is an estimate, not a guarantee of results.

## 9. System E – Academic Resource Center

- Shared library organized by academic year, semester, module, professor and type.
- Course PDFs, TP instructions, TD exercises, previous exam papers, correction sheets, reference documents.
- Versioning and permissions: teachers manage official materials; students can share approved resources.
- When a teacher publishes a new document, students enrolled in that module are notified.

## 10. System F – Smart Notifications

A notification engine that understands academic urgency, not one message per event:

- Your Java project deadline is in 48 hours.
- Your group has two unfinished tasks.
- Your teacher has published a new TP.
- Your submission has received feedback.
- Your exam is approaching and you have not revised two chapters.
- A teammate has assigned you a task.

Students configure notification preferences and quiet hours. Live delivery through WebSocket.

## 11. System G – Extras (only if time remains)

- **Academic gamification:** weekly goals, badges, study streaks, personal milestones; rewards consistency, not only grades.
- **Study partner matching:** classmates revising the same module, with similar availability or the same weak topics.
- **Academic performance insights:** which modules consume the most time, which activities are often late, where study performance improves.

## 12. Architecture and technology

Modular monolith: one Spring Boot application, one package per domain (`academic`, `activity`, `group`, `evaluation`, `exam`, `resource`, `notification`, `analytics`), each with controllers, services and repositories.

| Technology | Purpose |
| --- | --- |
| Java 21 | Main language |
| Spring Boot 3 | Backend |
| Spring Security + JWT | Authentication, roles, permissions |
| Spring Data JPA + PostgreSQL | Persistence |
| Thymeleaf (or JavaFX) | User interface, in Java |
| WebSocket | Live notifications |
| Apache PDFBox | PDF text extraction |
| JGit (optional) | Git contribution tracking |
| `AiProvider` interface | TF-IDF implementation and LLM API implementation |
| `StorageService` interface | Local file storage |
| Docker / Docker Compose | Deployment |
| JUnit + Mockito | Testing |

## 13. Database

| Domain | Tables |
| --- | --- |
| Users | users, roles, user\_roles |
| Academic | schools, academic\_years, semesters, modules, enrollments |
| Activities | activities, activity\_attachments |
| Groups | project\_groups, group\_members |
| Tasks | tasks, task\_comments, task\_submissions, submission\_versions |
| Evaluation | evaluations, grades, peer\_reviews |
| Resources | materials, material\_versions |
| Exams | quizzes, questions, quiz\_attempts, answers |
| AI and revision | study\_sessions, generated\_questions, concept\_mastery, review\_cards (SM-2 state) |
| Notifications | notifications, notification\_preferences |
| Tracking | activity\_logs, audit\_logs |

A `module` has a teacher and many enrolled students. A `project_group` belongs to a specific project activity. Main tables carry `school_id`.

## 14. Engineering challenges that make it more than CRUD

| Challenge | What is implemented |
| --- | --- |
| Progress calculation | Weighted tasks and accepted submissions |
| Workload optimization | Distribute tasks using available time and deadlines |
| Group risk detection | Inactive members, delayed projects, pace-based finish prediction |
| Smart scheduling | Feasible weekly study schedule, priority score |
| Adaptive learning | Weak-topic detection and targeted revision, SM-2 |
| Workflow management | Submission, review, correction, approval state machine |
| Real-time events | WebSocket notifications on project and academic events |

## 15. Security and quality

- Unit tests on the progress calculation, scheduler, SM-2, contribution and risk logic; integration tests on the main flows.
- Permission tests (a student cannot see another group; a teacher sees only their modules).
- Database optimization (indexes, avoiding N+1 queries).
- File upload security (type and size checks, safe file names).
- Concurrent updates inside a group handled with optimistic locking (`@Version`), with a test.

## 16. Scope: what to build

| Tier | Content |
| --- | --- |
| **Must (MVP)** | Auth and roles, academic structure, activities, groups, weighted progress, teacher dashboard, submissions and review |
| **Wow (choose 2–3)** | Smart Scheduler; group health and risk prediction; class heatmap; Exam Coach (PDF to quiz plus SM-2) |
| **Future work** | Git tracking, gamification, study partners, performance insights, multi-school interface |

Signature features recommended: **Group Intelligence**, **Smart Academic Planner**, **AI Exam Coach**. Git tracking is a good replacement if the teacher cares most about group fairness. Group Intelligence is the strongest differentiator, so protect its time first. The Exam Coach is the riskiest of the three: build quizzes and SM-2 first and the cited course assistant last. The roadmap below assumes near full-time work; with other classes running in parallel, follow the tiers strictly.

## 17. Eight-week roadmap

1. **Foundation:** Spring Boot architecture, PostgreSQL, authentication and JWT, roles, academic year, semester and module management.
2. **Academic activities:** projects, TPs, TDs, courses, exams; deadlines and priorities; personal dashboard; calendar and notifications.
3. **Group collaboration:** create and join groups, invitation codes, assign tasks, comments and attachments, progress calculation.
4. **Teacher workspace:** dashboard, group monitoring, submission and review system, feedback and evaluation, group risk indicators.
5. **Exam preparation:** course upload, PDF text extraction and chunking with page numbers, retrieval, course assistant with citation check, quiz generation, quiz evaluation and history, SM-2.
6. **Smart features:** workload calculation, smart study schedule, weakness detection, analytics, real-time notifications, readiness score.
7. **Testing and security:** unit and integration tests, permission tests, database optimization, upload security, concurrent group updates.
8. **Deployment:** Docker Compose, demo accounts and demo data, architecture documentation, recorded demo, GitHub repository with README.

## 18. Demo for the teacher (about 5 minutes)

1. The teacher publishes a Java project to 8 groups; the heatmap appears.
2. One group is red. Open it: member C did 5% of the work, projected finish is 4 days late.
3. Student dashboard: 21 h of work remaining and today's plan.
4. Upload the teacher's own course PDF, generate a quiz, answer badly on multithreading, and watch the readiness score and revision plan update.

In the presentation, show the tests on the algorithms, the package structure and the design patterns used. Prepare a README and a short architecture diagram.

## 19. Pilot

After week 8, test UniFlow with 20–30 classmates and a few teachers in your own class: an admin creates the year, teachers create modules and activities, students join, groups work, teachers monitor. Collect feedback and include the results in the presentation.

## 20. CV description

**UniFlow – Intelligent Academic Management and Learning Platform** (Java 21, Spring Boot, PostgreSQL, WebSocket, AI, Docker)

- Designed a structured academic management system with role-based access (admin, teacher, student).
- Developed collaborative project management with weighted progress tracking and verified contributions.
- Implemented teacher dashboards, class heatmap and group risk analytics.
- Integrated AI-powered course assistance, automatic quiz generation and spaced repetition.
- Built automated workload planning and real-time notifications.
- Implemented secure document management and a submission review workflow.

## 21. Deliberately excluded

- React, TypeScript, Tailwind, Python, Redis and MinIO from the other proposal: the project must be full Java, and they add setup and failure points without improving the demo. Redis and MinIO are unnecessary at this scale.
- Building every extra feature at once.

## 22. Verification checklist

Every item from both proposals and where it appears in this document.

| Item | Section |
| --- | --- |
| Roles student, teacher, admin | 3 |
| Academic hierarchy year → semester → module → activities | 3 |
| Module with teacher and enrolled students; groups tied to a project | 3, 13 |
| Dashboard, calendar, planner, priorities, search, filters | 5 |
| Deadline notifications and smart notification engine, preferences, quiet hours | 5, 10 |
| Workload calculation (21 h example) | 5 |
| Smart scheduler, priority score, deadline collisions | 5 |
| .ics export | 5 |
| Group creation, invite code, leader, task assignment, deadlines | 6 |
| Uploads, comments, project history | 6 |
| Weighted progress formula and example (65%) | 6 |
| Verified contribution and task-inflation protection | 6 |
| Git (JGit) contribution tracking | 6 |
| Group health indicator | 6 |
| Risk prediction by pace | 6 |
| Teacher workspace, ten capabilities | 7 |
| Inactive student detection, cross-group comparison | 7 |
| Class overview table and heatmap, at-risk list | 7 |
| Submission and review workflow with versions and feedback history | 7 |
| Course assistant grounded with page references | 8 |
| Quiz generation (MCQ, true/false, short answer, exercises) | 8 |
| Spaced repetition (SM-2) | 8 |
| Adaptive revision, mastery per concept | 8 |
| Exam readiness score with all five inputs, estimate not guarantee | 8 |
| Pure-Java TF-IDF fallback and swappable AI provider | 2, 12 |
| Resource center with versioning, permissions, upload notifications | 9 |
| Gamification, study partner matching, performance insights | 11 |
| Modular monolith, Java 21, Spring Boot 3, Security + JWT, PostgreSQL, JPA, WebSocket, Docker, JUnit + Mockito | 12 |
| Database tables, all domains | 13 |
| Seven non-CRUD engineering challenges | 14 |
| Testing, permissions, DB optimization, upload security, concurrency | 15 |
| Eight-week roadmap | 17 |
| Demo script, pilot, CV block | 18, 19, 20 |
| Decisions on who manages structure and single vs multi-school | 2 |
| Excluded technologies and reasons | 21 |
