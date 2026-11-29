# Pilot checklist

Use this checklist with 20–30 classmates during the pilot week.

## Before the session

- [ ] Fresh clone, `cp .env.example .env`, `docker compose up -d --build`.
- [ ] `curl http://127.0.0.1:8090/api/v1/ping` returns OK.
- [ ] Desktop starts with `bash scripts/run-desktop.sh`.
- [ ] Demo accounts can log in: admin, teacher, student01, student04.
- [ ] Dashboard shows 21 h for `demo.student01@uniflow.edu`.
- [ ] Heatmap shows eight groups and four milestones.

## During the session

- [ ] Participant logs in without a manual database edit.
- [ ] Participant finds the next task from the dashboard and scheduler.
- [ ] Participant resolves an invite code and sees group membership rules explained.
- [ ] Participant submits a file and sees the teacher review it.
- [ ] Participant receives a real-time notification.
- [ ] Participant uploads a PDF and answers a generated quiz question.
- [ ] Teacher identifies the red group and explains the risk flag.

## Feedback prompts

1. What did you do next after opening the student dashboard?
2. Was the recommended order believable? Why or why not?
3. Could you tell which group was in trouble and why?
4. Was the quiz question grounded in the uploaded PDF?
5. Which screen felt slow or confusing?
6. What would you change before using this in a real module?

## After the session

- [ ] Record defects with reproduction steps and screenshot.
- [ ] Capture timing for login, dashboard, heatmap, quiz generation.
- [ ] Run `bash scripts/backup.sh` before any schema or seed change.
- [ ] Decide: keep, change, or drop each "wow" feature.
