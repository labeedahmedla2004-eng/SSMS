# SSMS MASTER PLAN v2 (AI-EXECUTABLE SPECIFICATION)

Project: Smart Service Management System (SSMS) — appliance repair + plumbing business platform.
Baseline docs (still valid, this file extends them): `SSMS_Project_Research_and_SRS.md`, `SSMS_AI_Command_Execution.txt`.
If this file conflicts with the baseline docs, THIS FILE WINS.

---

## 0. HOW AN AI AGENT MUST READ THIS FILE

- Keywords: MUST / MUST NOT / SHOULD are binding. `[ASSUMPTION]` = decision made by the planner, may be changed by the owner. `[PENDING]` = business decision not yet confirmed; use the documented default and keep it configurable.
- IDs (P0..P13, R-xx, T-xx, PG-xx, EP-xx) are stable references. Cite them in commits and PROGRESS.md.
- Build order is defined in section 13. Never skip a phase gate.
- Never invent legal, tax, pricing or payment-provider rules. Use config defaults.

---

## 1. MISSION AND SCOPE

```yaml
product: SSMS
mission: One live website + one API + one database that runs the whole service business end to end.
services: [appliance_repair, plumbing]          # equal priority
customer_types: [residential, commercial]
technician_types: [employed, freelance]
payments: [cash, bank_transfer, online]         # online provider = PENDING
clients:
  web: single responsive web app, role-based portals
  mobile: Expo app for CUSTOMER and TECHNICIAN
topology:
  sites: 1                # one web app (all portals live inside it)
  api: 1
  database: 1             # PostgreSQL, never one DB per portal
  mobile_apps: 1
```

End-to-end flow (system of record = PostgreSQL):
Customer registers/books -> Manager reviews/approves -> Request becomes Job -> Manager assigns + schedules Technician -> Technician executes (diagnosis, parts, photos, signature) -> Manager/Admin verifies completion -> Accountant invoices -> Customer pays (cash / bank transfer / online) -> payment verified -> invoice paid -> Customer feedback -> everything audited. System Administrator governs users, roles, settings, data health and backups.

---

## 2. HARD CONSTRAINTS (NON-NEGOTIABLE)

- C-01 Backend enforces ALL authorization and business rules. Frontend checks are UX only.
- C-02 Every protected endpoint = authentication + permission check + record-level scope check (own / assigned / all).
- C-03 Money uses `NUMERIC(14,2)` in DB and `decimal.js` (or integer minor units) in code. Never JS floats.
- C-04 Payment/stock/invoice writes run inside DB transactions. Stock updates use row locks or atomic conditional updates.
- C-05 Issued invoices and confirmed payments are immutable. Corrections = void / credit note / refund / adjustment records.
- C-06 No hard delete of financial, audit or job history. Use `status` / `deleted_at`.
- C-07 No secrets in repo or clients. `.env.example` placeholders only.
- C-08 No fake payment success, no hard-coded roles, no mock auth in production code paths.
- C-09 Passwords hashed with argon2id. Never log passwords, tokens, OTP codes, card data. No raw card data stored ever.
- C-10 All input validated server-side with shared zod schemas.
- C-11 Every schema change = Prisma migration. Destructive migration requires written explanation in DECISIONS.md.
- C-12 Dev seed data is fake. Production seed creates only the first System Administrator via one-time bootstrap command.
- C-13 Do not claim a feature works unless implemented AND tested (see section 13 gates).

---

## 3. ARCHITECTURE

```text
Browser (React web, all portals) ─┐
Expo mobile (customer, technician)─┼─HTTPS─> Express REST API /api/v1 ──> Prisma ──> PostgreSQL
                                   │              │
                                   │              ├─> Object storage (photos, receipts, PDFs)
                                   │              ├─> Email provider (transactional)
                                   │              └─> Payment provider (server-side only, webhooks)
                                   └─ no client talks to DB or providers directly
```

### 3.1 Monorepo layout (pnpm workspaces)

```text
ssms/
├─ apps/
│  ├─ api/            # Express + TS. src/modules/<domain>/{routes,controller,service,repo,schemas,tests}
│  │  ├─ prisma/      # schema.prisma, migrations/, seed.ts
│  │  └─ src/{core,middleware,config,jobs,lib}
│  ├─ web/            # React + Vite + TS. src/{portals/<role>,shared,routes,api}
│  └─ mobile/         # Expo + TS. src/{screens,navigation,api,store}
├─ packages/
│  ├─ shared/         # zod schemas, DTO types, enums, permission keys, status machines
│  └─ config/         # eslint, tsconfig, prettier presets
├─ docs/              # API.md, ERD.md, DEPLOYMENT.md, RUNBOOK.md, USER_MANUAL.md
├─ .github/workflows/ # ci.yml, deploy-staging.yml, deploy-prod.yml
├─ PROGRESS.md  DECISIONS.md  .env.example  README.md
```

### 3.2 Technology decisions

```yaml
runtime: Node.js LTS
language: TypeScript strict
api: Express, zod validation, helmet, cors allowlist, express-rate-limit, pino logger, multer->S3 presigned uploads
orm: Prisma + PostgreSQL
auth: access JWT (15 min) + rotating refresh token (hashed in DB); web = httpOnly Secure SameSite cookie, mobile = secure store
hashing: argon2id
mfa: TOTP (required for SYSTEM_ADMIN and ACCOUNTANT; optional others)
web: React + Vite, React Router, TanStack Query, react-hook-form + zod, Tailwind CSS, accessible component set
mobile: Expo (React Native), React Navigation, TanStack Query, expo-secure-store, expo-notifications, expo-image-picker
pdf: server-side PDF generation for invoices/receipts
testing: Vitest (unit), Supertest (API integration, real test DB), Playwright (web e2e), Postman/OpenAPI docs
api_docs: OpenAPI 3 generated from zod schemas, served at /api/docs (disabled or auth-gated in prod)
email: transactional provider behind an interface (default placeholder driver logs to console in dev)
storage: S3-compatible bucket (Cloudflare R2 / S3) behind a StorageService interface
```

### 3.3 Database recommendation (decided)

- USE: managed PostgreSQL (Neon, Supabase Postgres, Railway or Render Postgres) with automated daily backups and point-in-time recovery if available.
- OPTIONAL LATER: Redis only for queue/cache/rate-limit store. Not in v1.
- DO NOT USE: MongoDB, SQLite in production, Firebase/Sheets as primary DB, one database per portal, float money columns.
- Access: only via API. No one edits live DB by hand. Prisma Studio allowed on local/staging only.

---

## 4. ROLES, PORTALS AND PERMISSIONS

### 4.1 Portals

| Portal key | Base route | Role(s) | Dashboard purpose |
|---|---|---|---|
| public | `/` | anonymous | marketing, login, register |
| customer | `/app` | CUSTOMER | my requests, invoices, appliances |
| manager | `/manager` | MANAGER | pending requests, dispatch board, team load |
| technician | `/tech` | TECHNICIAN | today's jobs, schedule, history |
| accountant | `/accounts` | ACCOUNTANT | receivables, payments to verify, expenses, P&L |
| staff | `/staff` | EMPLOYEE (+ custom roles) | own posts/records, tasks per granted permissions |
| admin | `/admin` | SYSTEM_ADMIN | users, roles, settings, audit, system health |

After login the API returns the user's portal; the web app redirects to it. A user can only open portals their permissions allow (route guard + API guard).

### 4.2 Permission model

Permission key format: `resource:action` with a **scope** stored on the role-permission link.
Scopes: `own` (records the user created/owns), `assigned` (records assigned to the user), `all`.

```yaml
roles_system: [SYSTEM_ADMIN, MANAGER, TECHNICIAN, ACCOUNTANT, EMPLOYEE, CUSTOMER]
custom_roles: SYSTEM_ADMIN can create roles by combining permission+scope pairs (stored in DB).
resolution: user.role -> role_permissions -> effective (permission, scope) set cached per request.
check: authorize(user, 'invoice:read', record) => has permission AND scope matches record relation.
```

Permission catalogue (keys; implement as constants in `packages/shared`):
`user:{read,create,update,suspend}`, `role:{read,manage}`, `setting:{read,update}`, `audit:read`, `backup:{read,trigger}`,
`customer:{read,create,update}`, `service:{read,manage}`, `appliance:{read,create,update}`,
`request:{read,create,review,approve,reject,cancel}`, `quote:{read,create,send}`,
`job:{read,create,update,assign,schedule,progress,complete,verify,cancel}`,
`technician:{read,create,update,deactivate}`,
`part:{read,manage}`, `supplier:{read,manage}`, `purchase:{read,create,receive}`, `stock:{adjust,read}`,
`invoice:{read,create,issue,void}`, `payment:{read,record,verify,refund}`, `expense:{read,create,approve}`, `payout:{read,create}`,
`warranty:{read,manage}`, `review:{read,create,respond}`, `ticket:{read,create,respond}`,
`report:{operational,financial,inventory,performance}`, `post:{read,create,update,delete}` (employee posts), `notification:read`.

### 4.3 Default matrix (A = all, O = own, S = assigned, – = none)

| Capability | ADMIN | MANAGER | TECH | ACCT | EMPLOYEE | CUSTOMER |
|---|---|---|---|---|---|---|
| Users / roles / settings | A | – | – | – | – | – |
| Audit log / backups | A | – | – | – | – | – |
| Customers | A | A | S(limited) | A(read) | – | O |
| Service catalogue | A | A(read) | A(read) | A(read) | – | A(read active) |
| Requests | A | A | – | – | – | O |
| Jobs | A | A | S | A(read) | – | O(read) |
| Technician profiles | A | A | O | – | – | – |
| Inventory / suppliers | A | A | S(use parts) | A(read) | – | – |
| Invoices | A(read) | A(read) | – | A | – | O(read) |
| Payments | A(read) | A(read) | – | A | – | O(pay, read) |
| Expenses / payouts | A(read) | – | – | A | – | – |
| Warranty claims | A | A | – | A(read) | – | – |
| Reports | A | operational | performance (own) | financial | – | – |
| Posts (employee) | A | A(read) | – | – | O (+ granted) | – |
| Feedback / tickets | A | A | – | – | – | O |

`[ASSUMPTION]` "Employee own posts" = an `employee_posts` entity (work reports, notes, internal announcements drafts). Employee sees and edits only own posts unless Admin grants `post:read` with scope `all`. Rename or remap if the owner means something else.

### 4.4 Account lifecycle

`invited -> active -> suspended -> deactivated`. Admin creates staff via invitation email (set-password link, expires 48h). Customers self-register with email verification. Suspend = revoke all refresh tokens immediately.

---

## 5. DATA MODEL (PostgreSQL via Prisma)

All tables: `id uuid pk`, `created_at`, `updated_at`; soft-delete where noted. Money = NUMERIC(14,2). Index every FK, every `status`, every `reference`, and date columns used in filters.

**Identity and access**
- `users`(email unique, phone, password_hash, role_id, status, mfa_enabled, mfa_secret_enc, failed_logins, locked_until, last_login_at, email_verified_at, must_change_password, locale, timezone)
- `roles`(key unique, name, is_system), `permissions`(key unique), `role_permissions`(role_id, permission_id, scope)
- `refresh_tokens`(user_id, token_hash, device_info, ip, expires_at, revoked_at, replaced_by_id)
- `password_reset_tokens`, `email_verification_tokens`, `invitations`(email, role_id, token_hash, expires_at, accepted_at)
- `login_events`(user_id, success, ip, user_agent, reason)

**People**
- `customers`(user_id nullable, type[residential|commercial], display_name, org_name, tax_id, billing_email, notes, status)
- `customer_contacts`(customer_id, name, phone, email, is_primary), `customer_addresses`(customer_id, label, line1, line2, city, region, postal_code, country, lat, lng, access_notes, is_default)
- `technicians`(user_id, type[employed|freelance], status, bio, commission_model jsonb [PENDING], max_jobs_per_day)
- `technician_skills`(technician_id, service_id|category_id, level), `technician_availability`(technician_id, weekday, start, end), `technician_time_off`
- `staff_profiles`(user_id, employee_code, department, title)

**Catalogue and assets**
- `service_categories`(key: appliance_repair|plumbing|…), `services`(category_id, name, description, base_price nullable, est_duration_min, is_active, form_schema jsonb)
- `appliance_brands`, `appliances`(customer_id, category, brand_id, model, serial_no, purchase_date, warranty_expires_on)

**Operations**
- `service_requests`(reference unique, customer_id, address_id, service_id, appliance_id?, urgency, description, preferred_start, preferred_end, source[customer|staff], created_by, status, rejection_reason)
- `request_status_history`(request_id, from, to, actor_id, reason)
- `quotes`(request_id|job_id, reference, items jsonb, total, valid_until, status[draft|sent|accepted|declined|expired])
- `jobs`(reference unique, request_id unique nullable, customer_id, address_id, service_id, appliance_id?, status, scheduled_start, scheduled_end, priority, completion_summary, customer_signature_attachment_id, completed_at)
- `job_assignments`(job_id, technician_id, role[lead|helper], status[offered|accepted|declined|released], assigned_by)
- `job_status_history`, `job_notes`(job_id, author_id, kind[diagnosis|work|internal], body), `job_parts`(job_id, part_id, qty, unit_cost, unit_price)
- `attachments`(owner_type, owner_id, storage_key, mime, size_bytes, uploaded_by, kind[photo|receipt|signature|document])

**Inventory**
- `parts`(sku unique, name, unit, quantity_on_hand, reorder_level, unit_cost, sell_price, supplier_id?, is_active)
- `suppliers`, `purchase_orders`(reference, supplier_id, status[draft|ordered|received|cancelled]), `purchase_order_items`
- `inventory_transactions`(part_id, type[purchase|job_use|adjustment|return], qty_delta, ref_type, ref_id, actor_id, note) — append-only

**Finance**
- `tax_rates`(name, rate_percent, is_default) [PENDING], `invoices`(reference unique, customer_id, job_id, status, issue_date, due_date, subtotal, tax_total, discount_total, total, amount_paid, balance, currency, issued_by, voided_reason)
- `invoice_items`(invoice_id, description, qty, unit_price, tax_rate_id, line_total)
- `payments`(reference, invoice_id, method[cash|bank_transfer|online], amount, status[pending|pending_verification|confirmed|failed|reversed], provider, provider_ref, proof_attachment_id, recorded_by, verified_by, verified_at)
- `refunds`(payment_id, amount, reason, status, approved_by), `credit_notes`
- `expenses`(category, amount, expense_date, description, receipt_attachment_id, status[submitted|approved|rejected], submitted_by, approved_by)
- `payouts`(technician_id, period_start, period_end, amount, status) [PENDING: freelance model]

**Warranty, engagement, system**
- `warranty_providers`, `warranty_claims`(reference, job_id, provider_id, status, claimed_amount, approved_amount), `warranty_claim_items`
- `notifications`(user_id, type, title, body, entity_type, entity_id, read_at), `notification_preferences`(user_id, channel, event_key, enabled), `push_tokens`
- `reviews`(job_id unique, customer_id, rating 1..5, comment, staff_response), `support_tickets`, `support_ticket_messages`
- `employee_posts`(author_id, title, body, visibility, status)
- `audit_logs`(actor_id, action, entity_type, entity_id, before jsonb, after jsonb, ip, user_agent, at) — append-only, no update/delete grants
- `system_settings`(key unique, value jsonb) — company profile, currency, timezone, working hours, tax defaults, SLA, email templates
- `reference_sequences`(key, year, last_value) — race-safe reference generator (REQ-2026-000123, JOB-…, INV-…)
- `backup_runs`(provider_ref, started_at, finished_at, status, restore_tested_at)

---

## 6. STATE MACHINES (enforced in `packages/shared` + API service layer)

```yaml
request:
  New: [Under Review, Cancelled]
  Under Review: [Approved, Rejected, Cancelled]
  Approved: [Converted to Job, Cancelled]
  Converted to Job: []
  Rejected: []
  Cancelled: []
job:
  New: [Pending, Cancelled]
  Pending: [Assigned, Cancelled]
  Assigned: [Scheduled, Pending, Cancelled]
  Scheduled: [In Progress, Assigned, Cancelled]
  In Progress: [On Hold, Waiting for Parts, Completed]
  On Hold: [In Progress, Cancelled]
  Waiting for Parts: [In Progress, Cancelled]
  Completed: [Invoiced]
  Invoiced: [Paid]          # system-driven only, derived from invoice
  Paid: []
  Cancelled: []
invoice:
  Draft: [Issued, Void]
  Issued: [Partially Paid, Paid, Overdue, Void]
  Partially Paid: [Paid, Overdue]
  Overdue: [Partially Paid, Paid, Void]
  Paid: []
  Void: []
payment:
  pending: [pending_verification, confirmed, failed]
  pending_verification: [confirmed, failed]
  confirmed: [reversed]
  failed: []
  reversed: []
```

Guards: Job->Scheduled needs an active assigned technician (R-04) and no unresolved conflict. Job->Completed needs completion_summary + at least one note (R-07). Job->Paid and Invoice->Paid are derived: `SUM(confirmed payments) >= total`. Direct writes to those statuses are rejected.

---

## 7. BUSINESS RULES

- R-01 Unique references for requests, jobs, invoices, payments, POs via `reference_sequences` inside a transaction.
- R-02 Only Approved requests convert to jobs; one job per request in v1.
- R-03 Only active technicians (employed or freelance) can be assigned.
- R-04 Scheduling conflict check: same technician, overlapping window -> warn; Manager may override with reason (audited).
- R-05 Technician sees only jobs assigned to them plus the customer info needed (name, phone, address, job details). Never invoices/prices unless permission granted.
- R-06 Parts used create `inventory_transactions(job_use)` and decrement stock atomically; negative stock rejected.
- R-07 Completion requires summary and signed-off checklist per service type.
- R-08 Invoice only for Completed jobs (or authorized manual charge with reason).
- R-09 Payment posting: cash = confirmed on record by ACCOUNTANT; bank transfer = pending_verification until verified; online = confirmed only via verified provider webhook/status fetch.
- R-10 Invoice status recalculated from confirmed payments in the same transaction as the payment write.
- R-11 Customers read only their own data; commercial customers may have multiple contacts/addresses `[PENDING consolidated billing]`.
- R-12 Every create/update/status change/permission change/login failure on sensitive areas writes `audit_logs`.
- R-13 Suspending a user revokes sessions immediately.
- R-14 Low stock (`quantity_on_hand <= reorder_level`) raises a notification to MANAGER/ADMIN.
- R-15 Overdue invoices flagged by a scheduled job daily.

---

## 8. API CATALOGUE (`/api/v1`, JSON, standard error shape `{error:{code,message,details}}`, cursor/page pagination, `?q=`, `?sort=`, filters)

```text
AUTH      POST /auth/register  /auth/login  /auth/refresh  /auth/logout  /auth/forgot-password  /auth/reset-password
          POST /auth/verify-email  /auth/accept-invite  /auth/mfa/setup  /auth/mfa/verify   GET /auth/me   GET/DELETE /auth/sessions
ADMIN     CRUD /users  POST /users/:id/{suspend,reactivate,reset-password}  CRUD /roles  GET /permissions  PUT /roles/:id/permissions
          GET/PUT /settings  GET /audit-logs  GET /system/health  GET/POST /system/backups  GET /system/export/:entity
CATALOG   CRUD /service-categories  /services  /appliance-brands
CUSTOMER  CRUD /customers  /customers/:id/{contacts,addresses,appliances}  GET /customers/:id/history
REQUEST   POST /requests  GET /requests  GET /requests/:id  POST /requests/:id/{review,approve,reject,cancel,convert}  GET /requests/:id/history
QUOTE     CRUD /quotes  POST /quotes/:id/{send,accept,decline}
JOB       GET /jobs  GET /jobs/:id  PATCH /jobs/:id  POST /jobs/:id/{assign,reassign,schedule,start,hold,wait-parts,resume,complete,verify,cancel}
          POST /jobs/:id/{notes,parts,attachments}  GET /jobs/:id/history   GET /schedule?from&to&technicianId
TECH      CRUD /technicians  /technicians/:id/{skills,availability,time-off}  GET /me/jobs  GET /me/schedule  POST /jobs/:id/{accept,decline}
INVENTORY CRUD /parts  /suppliers  /purchase-orders  POST /purchase-orders/:id/receive  POST /stock/adjust  GET /stock/transactions  GET /stock/low
INVOICE   POST /invoices  GET /invoices  GET /invoices/:id  POST /invoices/:id/{issue,void}  GET /invoices/:id/pdf
PAYMENT   POST /invoices/:id/payments  POST /payments/:id/{verify,reject,refund}  POST /payments/online/intent  POST /webhooks/payments/:provider
EXPENSE   CRUD /expenses  POST /expenses/:id/{approve,reject}   PAYOUT CRUD /payouts
WARRANTY  CRUD /warranty-providers  /warranty-claims  POST /warranty-claims/:id/submit
ENGAGE    GET /notifications  POST /notifications/:id/read  PUT /notification-preferences  POST /push-tokens
          POST /jobs/:id/review  GET /reviews  CRUD /tickets  /tickets/:id/messages  CRUD /posts
REPORTS   GET /reports/{requests,jobs,revenue,expenses,receivables,inventory,technicians,profit-loss}?from&to&format=json|csv
FILES     POST /uploads/presign  POST /uploads/confirm
OPS       GET /health  GET /ready
```

Every route: authenticate -> authorize(permission, scope) -> validate(zod) -> service (transaction where needed) -> audit.

---

## 9. PAGE CATALOGUE (about 58 pages; build as routes inside the one web app)

**Public (PG-01..09):** Home, Services, About, Contact, Login, Register, Forgot/Reset password, Privacy, Terms.
**Shared (PG-10..14):** Profile and security (password, MFA, sessions), Notification center, Notification preferences, 403, 404.
**Customer `/app` (PG-20..29):** Dashboard, Book service (wizard), My requests, Request detail/tracking, Appliances, Addresses, Invoices, Invoice detail + pay, Feedback, Support tickets.
**Manager `/manager` (PG-30..37):** Dashboard, Request queue, Request review, Jobs list, Job detail, Dispatch calendar, Technicians, Feedback and quality.
**Technician `/tech` (PG-40..45):** Dashboard (today), My jobs, Job detail + execution (diagnosis, parts, photos, signature), Schedule, History, Availability and time off.
**Accountant `/accounts` (PG-50..55):** Dashboard, Invoices, Invoice editor/detail, Payments and verification queue, Expenses, Financial reports.
**Employee `/staff` (PG-60..62):** Dashboard, My posts (list/editor), Granted-permission modules.
**Admin `/admin` (PG-70..79):** Dashboard, Users, Roles and permissions matrix, Customers, Service catalogue, Inventory and suppliers, Settings, Audit logs, System health and backups, Global reports.

Every list page: search, filters, sort, pagination, empty state, loading skeleton, error state, CSV export where reports apply.
Every form: inline validation, disabled-while-submitting, optimistic UI only where safe, unsaved-changes guard.

---

## 10. PROFESSIONAL FEATURE SET (CROSS-CUTTING, REQUIRED)

- Security: argon2id, lockout after N failures, rate limits per IP+account, helmet, strict CORS allowlist, CSRF protection for cookie auth, TOTP MFA (admin/accountant mandatory), session list + remote logout, invite-only staff onboarding, email verification, password policy, secure file upload (type/size allowlist, presigned URLs, private bucket).
- Observability: structured logs with request id, Sentry (web, mobile, api), `/health` + `/ready`, uptime monitor, slow-query logging.
- UX: dark mode, English + Urdu (i18n scaffold, RTL-ready), responsive, WCAG-minded, global search, keyboard-friendly tables, toasts, confirm dialogs for destructive actions, printable invoices.
- Ops: dispatch calendar, job urgency/SLA, service areas `[PENDING]`, quotes before work, customer digital signature on completion, recurring maintenance contracts for commercial customers (v1.1), freelance payouts `[PENDING]`.
- Comms: in-app notifications (MUST), email (SHOULD, provider interface), push for mobile (SHOULD), SMS/WhatsApp (COULD, provider interface).
- Data: CSV/PDF exports, admin data export, retention settings, privacy policy + terms pages, customer data export/delete request flow.
- Quality: OpenAPI docs, seed + demo data (dev only), Playwright smoke suite, load sanity test.

---

## 11. DEPLOYMENT AND DATABASE OPERATIONS

```yaml
environments: [local, staging, production]
web: static hosting (Vercel / Cloudflare Pages), custom domain, HTTPS
api: container or Node service (Render / Railway / Fly.io), health check /health, auto-deploy from main
database: managed PostgreSQL per environment (separate instances for staging and production)
storage: S3-compatible bucket per environment, private, presigned access
dns_tls: Cloudflare or registrar DNS, HTTPS enforced, HSTS
ci_cd: GitHub Actions: install -> typecheck -> lint -> unit -> integration (service Postgres) -> build -> deploy staging -> manual approval -> prisma migrate deploy -> deploy production
migrations: `prisma migrate deploy` on release; never `migrate reset` outside local
backups: daily automated + before every production migration; restore drill documented and run on staging before launch
secrets: platform secret store only
```

Required env vars (names only; values are never committed):
`DATABASE_URL, JWT_ACCESS_SECRET, JWT_REFRESH_SECRET, COOKIE_DOMAIN, CORS_ORIGINS, APP_BASE_URL, API_BASE_URL, STORAGE_ENDPOINT, STORAGE_BUCKET, STORAGE_ACCESS_KEY, STORAGE_SECRET_KEY, EMAIL_PROVIDER, EMAIL_API_KEY, EMAIL_FROM, PAYMENT_PROVIDER, PAYMENT_SECRET_KEY, PAYMENT_WEBHOOK_SECRET, SENTRY_DSN, DEFAULT_CURRENCY, DEFAULT_TIMEZONE, BOOTSTRAP_ADMIN_EMAIL`

Admin Panel data operations (the ONLY sanctioned way to manage data): user/role management, settings, audit viewer, export, backup status, restore-test log. Direct SQL on production requires written approval and is logged in RUNBOOK.md.

---

## 12. TEST MATRIX (MINIMUM)

Unit: totals/tax/discount math, balance calc, state machine guards, permission resolver, reference generator.
Integration (real Postgres): each endpoint x each role (allowed / forbidden / wrong-owner), partial payments, concurrent stock deduction, duplicate submit idempotency, webhook signature verification, refresh-token rotation + reuse detection.
E2E (Playwright): customer books -> manager approves -> assigns -> technician completes -> accountant invoices -> customer pays -> invoice Paid; admin creates role and user; employee sees only own posts.
Security: IDOR attempts across customers/technicians, SQLi/XSS inputs, rate limit, upload abuse, suspended-user token rejection.
Acceptance tests listed in baseline SRS section 26 MUST also pass.

---

## 13. BUILD PHASES (EXECUTE IN ORDER; EACH HAS A GATE)

Gate for every phase = typecheck clean + lint clean + all tests for this phase and earlier phases pass + migration applies from scratch + README/docs updated + `PROGRESS.md` updated + git commit `feat(Pn): ...`.

| Phase | Name | Deliverables | Extra gate |
|---|---|---|---|
| P0 | Foundation + deploy skeleton | monorepo, TS/lint/format, CI, Docker compose (Postgres) for local, health endpoints, staging deploy config + DEPLOYMENT.md draft | `/health` returns ok locally; CI green |
| P1 | Database | full Prisma schema (section 5), migrations, seed (dev), ERD doc | migrate from empty DB works; seed idempotent |
| P2 | Auth + RBAC + Admin core | register/login/refresh/logout, email verify, reset, invite, MFA, lockout, permission resolver, role/permission admin API, audit middleware, Admin portal shell (Users, Roles matrix, Settings, Audit) | role x endpoint authorization tests pass; token reuse detected |
| P3 | Catalogue + customers | services, categories, customers (residential/commercial), contacts, addresses, appliances + web screens | customer isolation test |
| P4 | Requests + quotes | customer booking wizard, staff booking, review/approve/reject/cancel, history, notifications | duplicate-submit test; reference uniqueness under concurrency |
| P5 | Jobs + dispatch | convert, technicians, skills, availability, assignment, conflict warnings, dispatch calendar, status machine | invalid transition rejected; inactive technician rejected |
| P6 | Technician + customer mobile/web | tech portal (web) + Expo tech and customer flows: assigned jobs, execution, notes, parts, photos, signature, push token | technician cannot read unassigned job |
| P7 | Inventory | parts, suppliers, POs, adjustments, job parts, low-stock alerts | concurrent deduction test; negative stock rejected |
| P8 | Finance | invoices, items, PDF, payments (cash, bank verify), expenses, refunds/void, payouts scaffold, accountant portal, provider interface for online | invoice never Paid without confirmed payments; issued invoice immutable |
| P9 | Online payment | integrate chosen provider ONLY if `PAYMENT_PROVIDER` decided; otherwise ship interface + sandbox adapter flagged non-production | webhook signature + idempotency tests |
| P10 | Warranty, feedback, support, employee posts | claims, reviews, tickets, employee portal with own-scope posts, custom roles end to end | employee cannot read others' posts |
| P11 | Dashboards + reports | per-portal dashboards, reports, CSV/PDF export, global search | report numbers verified against fixtures; permission-scoped |
| P12 | Hardening | security review checklist, rate limits, CSP, load sanity, a11y pass, i18n EN/UR, error pages, backup + restore drill on staging | all section 12 suites green |
| P13 | Production release | production env, domain + HTTPS, bootstrap first admin, runbook, user manual, release checklist, post-deploy smoke test | smoke e2e passes on production URL |

After P13: tag `v1.0.0`.

---

## 14. AGENT OPERATING PROTOCOL (FOR ONE-CLICK RUN)

1. Start: inspect repo and `PROGRESS.md`. If none exists, create it. Resume from the first phase not marked DONE.
2. Maintain `PROGRESS.md` (phase table, status, commit hash, test results, known limitations) and `DECISIONS.md` (every assumption/default used, with ID).
3. Per phase loop: plan briefly -> implement -> run typecheck, lint, tests -> self-review against this file (section 15) -> fix confirmed issues -> commit -> update PROGRESS.md -> continue to next phase automatically.
4. Work in small commits. Never leave the main branch broken.
5. STOP and ask the owner ONLY when: credentials/secrets/accounts are required (hosting, DB, email, payment), a destructive or irreversible action is needed, a `[PENDING]` decision has no safe default, or the same failure persists after 3 fix attempts. When stopping, state exactly what is needed and how to resume.
6. Never fabricate results. Report real command output summaries. If a check cannot run, say so.
7. Deployment: prepare all configs and docs. Perform live deployment only if the owner has supplied access; otherwise provide exact steps in `docs/DEPLOYMENT.md` and stop at P13 pending owner action.
8. Final message: phases completed, test counts, what is live vs prepared, remaining `[PENDING]` decisions, next recommended action.

---

## 15. SELF-REVIEW CHECKLIST (RUN AFTER EVERY PHASE)

- Does every new endpoint have authN, permission+scope check, zod validation, audit entry, and tests for allowed/forbidden/wrong-owner?
- Any money math outside decimal-safe code? Any float column?
- Any status changed by a direct write instead of the state machine?
- Any stock or payment write outside a transaction?
- Any secret, token, or PII in logs, repo, or client bundle?
- Any hard delete of financial/audit/job data?
- Any frontend-only permission check without backend equivalent?
- Do web and mobile use the same API contracts from `packages/shared`?
- Is `.env.example`, README, API docs, ERD updated?

---

## 16. PENDING BUSINESS DECISIONS (DEFAULTS IN BRACKETS; ALL CONFIGURABLE)

Legal name/branding [placeholder "SSMS"], country/city/currency/timezone [env defaults, set by owner], tax/VAT [0% default rate row, editable], pricing model [inspection-based quote], discount limits [manager up to config value], working hours [Mon-Sat 09:00-18:00], cancellation policy [free before assignment], commercial multi-site billing [off], freelance compensation [manual payout entry], bank verification process [accountant verifies with proof upload], online payment provider [none until chosen], multiple invoices per job [off], warranty workflow [manual claim tracking], data retention [indefinite, configurable], backup targets [daily, 30-day retention].

## 17. START-FROM-SCRATCH ROADMAP AND SOFTWARE REQUIREMENTS

Companion file: `SSMS_START_FROM_SCRATCH_CHECKLIST.md` (tick-box version for the team). This section is the machine-readable summary. The agent MUST verify the "local tools" below exist before P0 and MUST NOT install system-level software without telling the owner.

### 17.1 Seven stages

```yaml
stages:
  1_decide_and_register:   owner: product_owner   output: accounts + decisions list (section 16) + domain
  2_prepare_computer:      owner: developer       output: all local tools installed and verified
  3_create_project_repo:   owner: developer/agent output: GitHub repo, monorepo skeleton, CI green, local DB running (= phase P0)
  4_build_with_claude_code: owner: agent + reviewer output: phases P1..P12 done, gates passed, PROGRESS.md current
  5_staging_release:       owner: team            output: staging URL, full request-to-payment flow tested by testers
  6_production_launch:     owner: owner/developer output: production URL, HTTPS, first admin bootstrapped, restore drill passed (= phase P13)
  7_operate_and_improve:   owner: owner/admin     output: backups verified, monitoring alerts, dependency updates, backlog (v1.1)
```

### 17.2 Accounts and services required

```yaml
required_before_P0:
  - GitHub account + empty repository
  - Claude access for Claude Code (subscription or API)
required_before_staging_deploy:
  - managed PostgreSQL x2 (staging, production): Neon | Supabase Postgres | Railway | Render Postgres
  - API hosting: Render | Railway | Fly.io
  - web hosting: Vercel | Cloudflare Pages
  - object storage: Cloudflare R2 | S3-compatible bucket (private)
  - transactional email: Resend | Postmark | SendGrid
  - error monitoring: Sentry
required_before_production:
  - domain name + DNS control
  - payment provider chosen by country (only if online payments are in scope; otherwise cash + bank transfer only)
required_only_when_publishing_mobile:
  - Expo account
  - Google Play developer account
  - Apple Developer Program
note: confirm current free-tier limits and pricing of every provider before committing.
```

### 17.3 Local tools required (verify with the commands)

```yaml
hardware: 16 GB RAM comfortable; 8 GB minimum (with 8 GB use a cloud dev database instead of Docker)
tools:
  node:     {need: Node.js LTS,                verify: "node -v"}
  pnpm:     {need: pnpm,                       verify: "pnpm -v"}
  git:      {need: Git,                        verify: "git --version"}
  docker:   {need: Docker Desktop (local DB),  verify: "docker --version"}
  claude:   {need: Claude Code,                verify: "claude --version"}
  editor:   {need: VS Code or similar}
optional:
  - DBeaver or pgAdmin (view database)
  - Bruno or Postman (test API)
  - Expo Go on a phone (mobile preview)
  - Android Studio / Xcode only when native builds are needed
installed_by_project: [TypeScript, Express, Prisma, zod, argon2, pino, helmet, React, Vite, Tailwind, TanStack Query, Vitest, Supertest, Playwright, Expo]
```

### 17.4 Team roles

```yaml
product_owner: decides all [PENDING] items in section 16, approves releases
developer_reviewer: reviews each phase, owns accounts/secrets, runs deployments
tester: executes the section 12 end-to-end flow on staging and reports defects
```

### 17.5 Agent pre-flight (run before P0)

1. Verify the tools in 17.3; list anything missing and the exact install step; stop only if a required tool cannot be installed without owner action.
2. Confirm which accounts in 17.2 exist; mark missing ones in PROGRESS.md as "owner action needed" and continue with local work.
3. Never ask for secret values in chat; instruct the owner to place them in `.env` or the hosting platform's secret store.

---

END OF MASTER PLAN v2
