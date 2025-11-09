# Attendance Management System

A complete attendance system for generic **members**: login accounts (ADMIN / USER), member management, daily attendance marking, dashboard statistics, filtered reports, and CSV export.

Built with **Java Spring Boot + MySQL** on the backend and **React (Vite)** on the frontend, following the [Superpowers](https://github.com/obra/superpowers) workflow — spec in `docs/superpowers/specs/`, TDD-built plan in `docs/superpowers/plans/`, 23 backend tests (RED → GREEN).

## Features

- **Auth**: register/login with BCrypt passwords and stateless JWT. Roles: `ADMIN`, `USER`.
- **Members**: ADMIN creates/edits/deactivates members (unique code & email, optional group like team/department). USER can view.
- **Mark attendance**: bulk-mark a whole day (`PRESENT`, `ABSENT`, `LATE`, `LEAVE`, `HALF_DAY`); re-marking the same day updates instead of duplicating.
- **Dashboard**: active member count, per-status counts for a date, attendance %, per-member all-time %.
- **Reports**: filter by date range, member, status, group; paginated table; **CSV export** of the same filters.
- **Users** (ADMIN): list login accounts.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17+ (runs on JDK 25), Spring Boot 3.5.16, Spring Web / Security / Data JPA / Validation, JJWT 0.12.6, Lombok 1.18.48 |
| Database | **MySQL 8** (the requested/production DB) via the `mysql` Spring profile; **H2** for zero-setup local dev & tests |
| Frontend | React 19, Vite 7, react-router-dom 7 |
| Tests | JUnit 5 + Spring Test/MockMvc on H2 (23 tests); frontend verified with `npm run build` |

## Project structure

```
backend/                 Spring Boot API (com.captanraj.attendance)
  src/main/java/.../user        users, auth service, JWT login endpoints
  src/main/java/.../member      member domain + API
  src/main/java/.../attendance  records, dashboard, reports, CSV export
  src/main/java/.../security    JwtService + JwtAuthFilter
  src/main/java/.../config      SecurityConfig, seeded admin
  src/main/resources/
    application.yml             default: H2 in-memory (runs with zero setup)
    application-mysql.yml       MySQL profile
frontend/                React + Vite SPA (Dashboard, Members, Mark, Reports, Users)
docker-compose.yml       MySQL 8 for local development
docs/superpowers/        design spec + implementation plan (Superpowers workflow)
```

## Running locally

### Option A — zero setup (H2, recommended to try first)

Backend (Maven Wrapper — downloads Maven automatically, no install needed):

```powershell
cd backend
.\mvnw.cmd spring-boot:run        # Windows; ./mvnw on macOS/Linux
```

Frontend (second terminal):

```powershell
cd frontend
npm install
npm run dev                        # http://localhost:5173 (proxies /api to :8080)
```

Open http://localhost:5173 and log in with the seeded admin:

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |

Override the seed with env vars `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`, `APP_ADMIN_EMAIL`. Set a real `JWT_SECRET` (32+ characters) outside local dev — the default in `application.yml` is dev-only.

**Demo data:** on startup, if the database has no members, the app seeds 8 demo members (`M001`–`M008`, groups Alpha/Beta/Gamma) with attendance for the last 14 days excluding Sundays (~96 records), so the dashboard and reports are meaningful immediately. Disable with env var `APP_SEED_DEMO_DATA=false`.

### Option B — MySQL (as requested for production)

```powershell
docker compose up -d mysql         # MySQL 8 on localhost:3306, db attendance_db
cd backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql
```

Or point the `mysql` profile at any MySQL server with env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (see `application-mysql.yml`). Without Docker, create database `attendance_db` and user `attendance` / `attendance123` manually.

## API summary

All endpoints under `/api`; everything except `/api/auth/**` needs `Authorization: Bearer <JWT>`.

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Create USER account |
| POST | `/api/auth/login` | public | Get JWT |
| GET | `/api/members?onlyActive=` | any | List members |
| POST/PUT/PATCH | `/api/members`, `/api/members/{id}`, `/api/members/{id}/deactivate` | ADMIN | Create / edit / deactivate |
| POST | `/api/attendance/mark` | any | Bulk upsert a day's attendance `{date, entries:[{memberId,status,checkIn,checkOut,notes}]}` |
| PUT / DELETE | `/api/attendance/{id}` | any / ADMIN | Correct / delete a record |
| GET | `/api/attendance?from&to&memberId&status&group&page&size` | any | Paginated report |
| GET | `/api/attendance/export.csv` (same filters) | any | CSV download |
| GET | `/api/dashboard?date=` | any | Totals, today's counts & %, per-member % |
| GET | `/api/users` | ADMIN | List login accounts |

Errors are JSON: `{timestamp, status, error, message, path}` — 400 validation, 401 unauthenticated, 403 wrong role, 404 missing, 409 duplicate username/email/member code.

## Tests

```powershell
cd backend
.\mvnw.cmd test                    # 23 tests: services (TDD) + MockMvc security/API
cd ..\frontend
npm run build                      # production build check
```

Coverage highlights: duplicate registration/member fields → 409, BCrypt hashing, wrong-password 401, same-day re-mark updates (no duplicates), inactive member marking rejected, dashboard % with zero records, report filters, CSV contents, 401 without token, 403 for USER creating members/deleting records, demo seeder creates data once and is idempotent.

## Superpowers (OpenCode)

Superpowers was installed for OpenCode (`~/.config/opencode/opencode.json` → `plugins: ["superpowers@git+https://github.com/obra/superpowers.git"]`, V2 syntax). **Restart OpenCode** so the plugin loads; then skills such as `brainstorming` trigger automatically. This project was built following that workflow: see `docs/superpowers/specs/2026-12-10-attendance-management-system-design.md` and `docs/superpowers/plans/2026-12-10-attendance-management-system.md`.
