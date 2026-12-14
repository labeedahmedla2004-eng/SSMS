# SSMS — START FROM SCRATCH CHECKLIST

Use this with `SSMS_MASTER_PLAN_v2.md` (section 17) and `RUN_SSMS_ONE_CLICK_PROMPT.md`.
Tick each box as the team completes it. Do not move to the next stage until the current stage is fully ticked.

Roles: **PO** = product owner, **DEV** = developer/reviewer, **QA** = tester.

---

## Overview

| Stage | Name | Owner | Done when |
|---|---|---|---|
| 1 | Decide and register | PO | accounts created, decisions written down |
| 2 | Prepare your computer | DEV | every tool verified by command |
| 3 | Create project and repo | DEV + Claude Code | repo exists, CI green, local DB runs |
| 4 | Build with Claude Code | Claude Code + DEV | phases P1 to P12 pass their gates |
| 5 | Staging release | QA + PO | full request-to-payment flow passes on staging |
| 6 | Production launch | PO + DEV | live HTTPS site, first admin created, restore drill passed |
| 7 | Operate and improve | PO + DEV | backups, alerts, updates running |

---

## Stage 1 — Decide and register (PO)

### 1A. Business decisions (write the answers in `DECISIONS.md`)
- [ ] Business name and branding
- [ ] Country, city, currency, timezone
- [ ] Tax / VAT rate (or none)
- [ ] Payment methods: cash / bank transfer / online (which provider?)
- [ ] Pricing model: fixed price list or inspection-based quote
- [ ] Working hours and cancellation policy
- [ ] Freelance technician payment rule (fixed, percentage, per job)
- [ ] Who is the first System Administrator (name + email)
- [ ] What "employee own posts" means for your business (confirm or change the plan's assumption)

### 1B. Accounts
- [ ] GitHub account + empty private repository
- [ ] Claude access for Claude Code (subscription or API)
- [ ] Managed PostgreSQL: staging instance (Neon / Supabase / Railway / Render)
- [ ] Managed PostgreSQL: production instance (separate from staging)
- [ ] API hosting (Render / Railway / Fly.io)
- [ ] Web hosting (Vercel / Cloudflare Pages)
- [ ] File storage bucket, private (Cloudflare R2 / S3)
- [ ] Transactional email provider (Resend / Postmark / SendGrid)
- [ ] Sentry account (error monitoring)
- [ ] Domain name purchased and DNS access confirmed
- [ ] Payment provider account (only if online payments are in scope)
- [ ] Expo account (mobile app)
- [ ] Google Play developer account (only when publishing the mobile app)
- [ ] Apple Developer Program (only when publishing the mobile app)
- [ ] Confirmed current free-tier limits and pricing of every provider above

### 1C. Team
- [ ] Product owner named
- [ ] Developer/reviewer named
- [ ] Tester named
- [ ] Secrets rule agreed: passwords and API keys go only in `.env` or the hosting secret store, never in chat or the repo

**Stage 1 gate:** all boxes ticked or consciously marked "later" with a reason.

---

## Stage 2 — Prepare your computer (DEV)

Hardware: 16 GB RAM is comfortable, 8 GB is the minimum. With 8 GB, use a cloud development database and skip Docker.

| Tool | Why | Verify with | Installed |
|---|---|---|---|
| Node.js LTS | runs API, web build | `node -v` | [ ] |
| pnpm | package manager | `pnpm -v` | [ ] |
| Git | version control | `git --version` | [ ] |
| Docker Desktop | local PostgreSQL | `docker --version` | [ ] |
| Claude Code | builds the project | `claude --version` | [ ] |
| VS Code (or similar) | editor | opens | [ ] |

Optional:
- [ ] DBeaver or pgAdmin (look inside the database)
- [ ] Bruno or Postman (test the API)
- [ ] Expo Go app on a phone (preview mobile app)
- [ ] Android Studio / Xcode (only for native mobile builds)

- [ ] Git configured with your name and email
- [ ] Logged in to GitHub from this computer
- [ ] Logged in to Claude Code

**Stage 2 gate:** every required tool prints its version.

---

## Stage 3 — Create project and repo (DEV + Claude Code) = phase P0

- [ ] Project folder created and connected to the GitHub repo
- [ ] These four files copied into the folder root: `SSMS_MASTER_PLAN_v2.md`, `SSMS_Project_Research_and_SRS.md`, `SSMS_AI_Command_Execution.txt`, `SSMS_START_FROM_SCRATCH_CHECKLIST.md`
- [ ] Monorepo created: `apps/api`, `apps/web`, `apps/mobile`, `packages/shared`
- [ ] Linting, formatting and TypeScript strict mode working
- [ ] GitHub Actions runs checks on every push and is green
- [ ] Local database starts (Docker or cloud dev database)
- [ ] `/health` endpoint answers locally
- [ ] `.env.example` exists, real `.env` is in `.gitignore`
- [ ] `PROGRESS.md` and `DECISIONS.md` exist

**Stage 3 gate:** CI green, health check OK, first commit pushed.

---

## Stage 4 — Build with Claude Code (phases P1 to P12)

Paste the prompt from `RUN_SSMS_ONE_CLICK_PROMPT.md`. If it stops, send `CONTINUE`. After every phase the DEV checks `PROGRESS.md` and the test results.

| Phase | What gets built | DEV verified |
|---|---|---|
| P1 | Database schema, migrations, dev seed | [ ] |
| P2 | Login, roles, permissions, admin core, audit log | [ ] |
| P3 | Service catalogue, customers, appliances | [ ] |
| P4 | Requests, quotes, notifications | [ ] |
| P5 | Jobs, technicians, dispatch calendar | [ ] |
| P6 | Technician and customer mobile/web flows | [ ] |
| P7 | Inventory, suppliers, purchase orders | [ ] |
| P8 | Invoices, payments, expenses, accountant portal | [ ] |
| P9 | Online payments (only if a provider is chosen) | [ ] |
| P10 | Warranty, feedback, support, employee portal | [ ] |
| P11 | Dashboards and reports | [ ] |
| P12 | Security hardening, languages, load check | [ ] |

DEV review questions after each phase:
- [ ] Tests pass (real numbers shown, not just "done")?
- [ ] Each role sees only what it should (customer, technician, employee tests)?
- [ ] No secrets in the repo?
- [ ] Money, stock and status rules respected (plan section 15)?

---

## Stage 5 — Staging release (QA + PO)

- [ ] Staging web, API and database deployed
- [ ] Staging email and file storage working
- [ ] QA runs the full flow: customer books → manager approves and assigns → technician completes → manager verifies → accountant invoices → customer pays → payment verified → invoice paid → feedback
- [ ] QA tests: partial payment, cash payment, bank transfer verification, rejected request, job on hold for parts
- [ ] QA tests access: customer cannot see others' data, technician cannot see unassigned jobs, employee sees only own posts
- [ ] Admin creates a new role and a new user; suspended user is logged out
- [ ] Phone check on the mobile app (Expo Go)
- [ ] Backup taken and restore tested on staging
- [ ] PO signs off the demo

**Stage 5 gate:** QA report with zero open critical defects.

---

## Stage 6 — Production launch (PO + DEV) = phase P13

- [ ] Production database, API, web, storage created (separate from staging)
- [ ] Domain connected, HTTPS working
- [ ] Production secrets set in the hosting secret store
- [ ] Migrations applied with `prisma migrate deploy`
- [ ] First System Administrator created with the one-time bootstrap command
- [ ] Admin MFA turned on
- [ ] Privacy policy and terms pages reviewed by the PO
- [ ] Post-deploy smoke test passes on the live URL
- [ ] Backup taken immediately before launch
- [ ] `v1.0.0` tagged

---

## Stage 7 — Operate and improve

- [ ] Daily backups confirmed running; one restore drill each quarter
- [ ] Uptime monitor and Sentry alerts reach a real person
- [ ] Dependency and security updates reviewed on a schedule
- [ ] Audit log reviewed by the admin regularly
- [ ] User manual shared with staff; short training done per role
- [ ] Feedback list kept for v1.1 (recurring maintenance contracts, SMS/WhatsApp, service areas)
