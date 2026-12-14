# SSMS — ONE-CLICK RUN PROMPT

## How to use
1. Make an empty folder (or your existing repo) and open it in your AI coding agent (Claude Code, Cursor, Codex, etc.).
2. Copy these files into the project root: `SSMS_MASTER_PLAN_v2.md`, `SSMS_Project_Research_and_SRS.md`, `SSMS_AI_Command_Execution.txt`, `SSMS_START_FROM_SCRATCH_CHECKLIST.md`. Finish stages 1 and 2 of the checklist first (accounts and tools).
3. Paste the prompt below. Press enter. If the agent stops (limit or a question), paste `CONTINUE` and it resumes from `PROGRESS.md`.

---

## PROMPT (copy everything inside the box)

```text
You are a senior architect, full-stack TypeScript engineer, database engineer, DevOps engineer and QA engineer.

Read these files completely before doing anything:
1. SSMS_MASTER_PLAN_v2.md   (primary specification, wins on conflicts)
2. SSMS_Project_Research_and_SRS.md
3. SSMS_AI_Command_Execution.txt
4. SSMS_START_FROM_SCRATCH_CHECKLIST.md

Then build the Smart Service Management System autonomously by executing phases P0 to P13 from section 13 of SSMS_MASTER_PLAN_v2.md, in order, following section 14 (Agent Operating Protocol) exactly.

Rules:
- Inspect the repo and PROGRESS.md first; resume from the first phase not marked DONE.
- Obey every hard constraint in section 2. Never fake payments, auth, stock or test results.
- After each phase: run typecheck, lint and tests, run the section 15 self-review, fix confirmed issues, commit, update PROGRESS.md and DECISIONS.md, then continue automatically to the next phase without waiting for me.
- Stop and ask me ONLY for: credentials or accounts (hosting, database, email, payment), destructive or irreversible actions, a [PENDING] decision with no safe default, or a failure that persists after 3 fix attempts. When you stop, tell me exactly what you need and how to resume.
- Use the documented defaults for all [PENDING] business decisions and keep them configurable.
- Prepare full deployment configuration and docs. Deploy live only if I have given you access; otherwise finish with exact steps in docs/DEPLOYMENT.md.
- Finish with a report: phases done, real test counts, what is live vs prepared, remaining pending decisions, next action.

Begin now: run the pre-flight in section 17.5 of the master plan (verify local tools and list missing accounts), report the repository state in two lines, then start P0.
```

---

## RESUME PROMPT (if the agent stops)

```text
CONTINUE. Re-read SSMS_MASTER_PLAN_v2.md section 14 and PROGRESS.md, then resume from the first incomplete phase under the same rules.
```
