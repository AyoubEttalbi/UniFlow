# Five-minute UniFlow demo

This script matches the seeded demo dataset created when `APP_DEMO_ENABLED=true` (the default in `.env.example` and `compose.yaml`).

## 00:00–00:45 — Setup and seed

```bash
cp .env.example .env
docker compose up -d --build
curl http://127.0.0.1:8090/api/v1/ping
bash scripts/run-desktop.sh
```

Pre-warm the build before starting the clock. Say: "The stack seeds one 2026–2027 year, semester 5, four modules, 24 students, two teachers, eight project groups and weighted tasks on startup. No manual database edits."

## 00:45–01:45 — Student dashboard

Log in as `demo.student01@uniflow.edu` / `Demo1234!`.

Show the Dashboard tab: **21 h remaining**, recommended daily load, and today's ordered plan. Open Scheduler and generate a seven-day plan; point out capacity and collision reporting.

## 01:45–02:45 — Group intelligence

Log in as `demo.teacher@uniflow.edu` / `Demo1234!`.

Open Teacher → Intelligence. Select the demo project. Show the heatmap with four milestones and eight groups. Highlight **Demo Group C** as the watch/alert case (low progress, overdue task, risk flag), then open its contribution, health and risk panels.

## 02:45–03:45 — Submission workflow

As `demo.student04@uniflow.edu`, open Groups → Demo Group D → Implementation and upload a small text file. Switch back to the teacher and open Teacher → Review Queue. Review the submission as `UNDER_REVIEW`, then mark it approved. Mention version history and feedback history.

## 03:45–04:30 — Notifications

Switch to `demo.student01@uniflow.edu`. Show the Notifications tab and unread badge. Explain quiet hours, muted types, dedup and the live WebSocket push. Open Preferences and toggle a muted type.

## 04:30–05:00 — Exam Coach and close

Upload a course PDF as the teacher, generate a quiz, answer one question, show the page citation and review card, then close on the readiness score. End with: "One Java stack, one database, one desktop client — decisions are computed, not just displayed."

## Troubleshooting

- `curl` fails: wait for the backend healthcheck or run `docker compose logs -f backend`.
- Desktop cannot connect: pass `-Duniflow.api.base=http://127.0.0.1:8090`.
- Seed data missing: confirm `APP_DEMO_ENABLED=true` in `.env`, then `docker compose up -d --force-recreate backend`.
