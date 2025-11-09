# Attendance Management System — Design

Date: 2026-12-10
Status: Approved implicitly by requester answers (see Decision log) + "complete the project" instruction, which per `using-superpowers` takes precedence over the brainstorming gate wait.

## Intent / Why

A complete, runnable attendance system for **generic members** (not school-specific students and not office employees): an organization/group maintains a member list, authorized users mark attendance per day, and everyone can see statistics and filtered reports with CSV export.

## Goals

- Login accounts with two roles: **ADMIN** and **USER**.
- Member management: create/edit/deactivate members, unique email and member code.
- Daily attendance: mark/bulk-mark `PRESENT | ABSENT | LATE | LEAVE | HALF_DAY`, same-day re-mark updates (upsert, never duplicates).
- Dashboard: today's counts, total members, overall attendance percentage, per-member percentage.
- Reports: filter by date range, member, status, group; paginated; CSV export of the same filter.
- React (Vite) frontend talking to a Spring Boot REST API with JWT auth.

## Non-goals (v1)

- Leave requests workflow, holidays/weekend rules, notifications, QR/biometric check-in, multi-tenant organizations, refresh tokens. (YAGNI — user picked "Core full app".)

## Constraints

- Requested stack: **Java Spring Boot + MySQL + React (Vite)**.
- This machine has Java 25 + Node 24, but **no Maven, MySQL, or Docker**. Therefore:
  - Ship Maven Wrapper so `mvnw` bootstraps Maven.
  - Default/`test` profile uses H2; `mysql` profile (env-selected) uses MySQL, plus `docker-compose.yml` for MySQL locally.
  - These are build calls by the builder, marked as my calls below.
- Passwords BCrypt-hashed; JWT secret from env with a dev-only default.

## Approaches considered

1. **Spring Boot 3.5 + JPA + Security/JWT + MySQL (profile) / H2 (test), React+Vite SPA** — chosen. Matches requested stack; H2 profile makes it verifiable here without MySQL.
2. Spring Boot 4.2 — newest, Java 25 native, but starter artifacts were reorganized in Boot 4 (e.g. `spring-boot-starter-webmvc`); higher guess-risk. Fallback only if Boot 3.5 fails on Java 25 (build evidence decides).
3. Single-language (Python/Node) app — rejected: requester explicitly chose Java/MySQL/React.

## Data model

- `users`: id, username (unique), email (unique), password_hash, role `ADMIN|USER`, enabled, created_at.
- `members`: id, member_code (unique), full_name, email (unique), phone, group_name (nullable, generic: team/department/class…), active, created_at, updated_at.
- `attendance_records`: id, member_id FK, date, status enum, check_in, check_out (nullable times), notes, marked_by FK→users, created_at, updated_at, **unique(member_id, date)**.

A *member* is a person whose attendance is taken; a *user* is a login account. They are deliberately separate (a USER can mark many members; members need no account).

## API (all under `/api`, JWT Bearer except auth)

- `POST /api/auth/register` `{username,email,password}` → USER account.
- `POST /api/auth/login` `{username,password}` → `{token, username, role}`.
- `GET/POST/PUT /api/members`, `PATCH /api/members/{id}/deactivate` — write: ADMIN only; read: any authenticated.
- `GET /api/users` (ADMIN) — list accounts.
- `POST /api/attendance/mark` `{date, entries:[{memberId,status,checkIn,checkOut,notes}]}` — authenticated (upsert per member+date).
- `PUT /api/attendance/{id}` — correct a record (ADMIN or marker; v1: any authenticated, documented).
- `DELETE /api/attendance/{id}` — ADMIN only.
- `GET /api/attendance?from&to&memberId&status&group&page&size` — paginated report.
- `GET /api/attendance/export.csv` (same filters) — `text/csv` download.
- `GET /api/dashboard?date=` — totals, today-by-status counts, attendance %, recent per-member %.

Errors: JSON `{timestamp,status,error,message,path}`, 400 validation/business, 401 unauthenticated, 403 wrong role, 404 missing, 409 duplicate unique fields.

## Frontend (React + Vite, react-router-dom)

Pages: Login, Register, Dashboard (stat cards + CSS bars), Members (CRUD for ADMIN, read-only for USER), Mark Attendance (date picker + per-member status select, bulk save), Records/Reports (filters + table + CSV export button), Users (ADMIN only). Token in `localStorage`, protected routes, role-aware nav. No chart/CSS frameworks — zero extra deps beyond router.

## Testing (TDD, per superpowers:test-driven-development)

Service tests on H2 (real JPA, no mock-only behavior): registration duplicates + BCrypt, login failure, member duplicates/inactive, bulk-mark upsert (no dup per day), marking inactive member rejected, stats math, filtered report, CSV content. Controller/security integration tests: 401 unauthenticated, 403 USER-creates-member, ADMIN happy path end-to-end. Frontend verified with `npm run build`. Every cycle: watch RED, implement minimal GREEN, full suite green.

## Decision log (requester answers, 2026-12-10)

- Audience: generic members. Stack: Java Spring Boot + MySQL + React (Vite). Scope: Core full app. Roles: Admin + User(s).
- Builder calls: Maven Wrapper for missing Maven; H2 default/test profile + MySQL profile + docker-compose (missing MySQL/Docker); Boot 3.5.16 first, 4.2 fallback on build evidence; ADMIN seeds via `app.admin.*` properties/env on first boot; JWT (jjwt) stateless auth.
