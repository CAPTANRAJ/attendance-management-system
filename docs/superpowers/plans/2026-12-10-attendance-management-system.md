# Attendance Management System Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete generic-member attendance system: Spring Boot + MySQL REST API (JWT, ADMIN/USER) and React (Vite) frontend with members, daily marking, dashboard, reports and CSV export.

**Architecture:** Layered Spring Boot backend (`backend/`, package `com.captanraj.attendance`, domain packages `user|member|attendance|security|config|common`); SPA in `frontend/` calls `/api` with a Bearer JWT. MySQL is the `mysql` profile; H2 is default/test so the build is verifiable without a MySQL server. TDD (RED→GREEN) per task on the backend; frontend verified by production build.

**Tech Stack:** Java 17 target on JDK 25, Spring Boot 3.5.16 (fallback 4.2.0 on Java-25 build evidence), Spring Web/Security/Data JPA/Validation, jjwt 0.12.6, H2 (dev/test), MySQL Connector/J, Maven Wrapper; React 19 + Vite + react-router-dom.

**Spec:** `docs/superpowers/specs/2026-12-10-attendance-management-system-design.md`

## Global Constraints

- Roles exactly `ADMIN`, `USER`. Statuses exactly `PRESENT, ABSENT, LATE, LEAVE, HALF_DAY`.
- Unique: `users.username`, `users.email`, `members.member_code`, `members.email`, `(attendance_records.member_id, attendance_records.date)`.
- Passwords BCrypt only; JWT secret from `JWT_SECRET` env (dev default in `application.yml`, marked dev-only).
- No MySQL/Maven/Docker on this machine: Maven Wrapper + H2 default profile + `docker-compose.yml` (MySQL 8) are mandatory deliverables.
- Error body shape: `{timestamp,status,error,message,path}`.

## Review Focus

- Re-marking the same member+date with a different status → update in place, exactly one row (test pins it).
- Marking attendance for an inactive/deleted member → 400, nothing saved (test pins it).
- Duplicate member email/code or username/email on register → 409, not a 500 stack trace (test pins it).
- USER role calling ADMIN-only endpoints (create member, delete record, list users) → 403; no token → 401 (test pins it).
- Empty report/export and a member with zero records → 200 with empty/zero stats, `attendancePercent = 0`, no divide-by-zero (test pins it).

---

### Task 1: Backend scaffold + Maven Wrapper

**Files:**
- Create: `backend/pom.xml`, `backend/src/main/resources/application.yml`, `application-test.yml` (in `src/test/resources`), `backend/src/main/java/com/captanraj/attendance/AttendanceApplication.java`
- Test: `backend/src/test/java/com/captanraj/attendance/AttendanceApplicationTests.java` (`contextLoads`)
- Generate: `backend/mvnw`, `backend/mvnw.cmd`, `backend/.mvn/wrapper/*` via downloaded Maven `wrapper:wrapper`

**Interfaces:**
- Produces: Boot 3.5.16 parent, `java.version=17`, starters web/security/data-jpa/validation/test/security-test, h2 runtime, mysql-connector-j runtime, jjwt 0.12.6. H2 URL `jdbc:h2:mem:attendance;DB_CLOSE_DELAY=-1`, `ddl-auto=create-drop` in test.

- [ ] Step 1 (RED): write `contextLoads` test + `pom.xml` with **no** application class; run `mvnw -pl backend test` → compile fails (class missing).
- [ ] Step 2 (GREEN): add `AttendanceApplication` + `application.yml`; run → `contextLoads` PASS on JDK 25. If Boot 3.5 fails on Java 25, switch parent to 4.2.0 and record the error→fix in the commit/PR description.
- [ ] Step 3: generate wrapper; commit `build: scaffold Spring Boot backend with Maven wrapper`.

### Task 2: Members + attendance domain services (TDD)

**Files:**
- Create: `member/{Member,MemberRepository,MemberService,MemberRequest,MemberResponse,MemberController}.java`, `attendance/{AttendanceRecord,AttendanceStatus,AttendanceRepository,AttendanceService,AttendanceController,MarkRequest,AttendanceResponse,ReportRow…}.java`, `common/{ApiException,GlobalExceptionHandler}.java`, `config/…` minimal (see Task 3 for security)
- Test: `member/MemberServiceTest.java`, `attendance/AttendanceServiceTest.java`

**Interfaces:**
- Produces: `MemberService.create(MemberRequest)->MemberResponse`, `update(id,req)`, `deactivate(id)`, `listActive()`; `AttendanceService.markBulk(LocalDate, List<MarkEntry>, User markedBy)->List<AttendanceResponse>` (upsert by member+date; rejects inactive member), `report(from,to,memberId,status,group,Pageable)`, `exportCsv(same filters)->String`, `dashboard(LocalDate)->DashboardResponse{totalMembers,todayCounts map,attendancePercent,perMember:[{memberId,name,percent,markedDays}]}`.

- [ ] Step 1 (RED): tests — duplicate member email/code → `ApiException(409)`; bulk-mark creates 2 rows then re-mark same date/member changes status with count still 2 rows total per member; inactive member mark → 400; dashboard % with 0 records = 0; CSV header `date,memberCode,memberName,status,checkIn,checkOut,notes`.
- [ ] Step 2: run → FAIL (types missing). Step 3: implement entities/repos/services/exception handler minimally. Step 4: run full backend tests → PASS. Step 5: commit.

### Task 3: Auth — users, BCrypt, JWT, Spring Security

**Files:**
- Create: `user/{User,Role,UserRepository,AuthService,AuthController,RegisterRequest,LoginRequest,AuthResponse,UserResponse}.java`, `security/{JwtService,JwtAuthFilter}.java`, `config/SecurityConfig.java`, `config/DataInitializer.java` (seed ADMIN from `app.admin.username/password/email` properties, default `admin/admin123`, idempotent)
- Test: `user/AuthServiceTest.java`

**Interfaces:**
- Produces: `AuthService.register(RegisterRequest)->UserResponse` (USER role, duplicates→409), `login(username,password)->AuthResponse{token,username,role}` (bad creds→401), `JwtService.generate(User)/validateAndGetUsername(token)`. Security: stateless, `/api/auth/**` public, member/record writes per spec, `GET /api/users` ADMIN-only, CSRF off, CORS for `http://localhost:5173`.

- [ ] Step 1 (RED): tests — register hashes password (not plaintext) + duplicate email 409; login wrong password 401; login OK returns token containing username. Step 2: run → FAIL. Step 3: implement. Step 4: PASS. Step 5: commit.

### Task 4: REST security integration (MockMvc)

**Files:**
- Create/Modify: controllers from Tasks 2–3 wired through `SecurityConfig`; `attendance/AttendanceController` export sets `text/csv` + attachment header.
- Test: `ApiSecurityTest.java` (@SpringBootTest + @AutoConfigureMockMvc)

**Interfaces:**
- Consumes all above. Proves: no token `GET /api/members` → 401; USER `POST /api/members` → 403; ADMIN full flow register→login→create member→mark→report→CSV 200.

- [ ] Step 1 (RED): write the 4.exact assertions above → FAIL. Step 2: implement remaining controller/security wiring. Step 3: full `mvnw test` PASS. Step 4: commit.

### Task 5: React (Vite) frontend

**Files:**
- Create: `frontend/package.json` (react, react-dom, react-router-dom; scripts dev/build/preview), `vite.config.js` (proxy `/api`→`localhost:8080`), `index.html`, `src/main.jsx`, `src/App.jsx`, `src/api.js` (fetch wrapper + token), `src/AuthContext.jsx`, `src/pages/{Login,Register,Dashboard,Members,MarkAttendance,Reports,Users}.jsx`, `src/components/Layout.jsx`, `src/styles.css`
- Test: `npm run build` (production build is the check; no fabricated unit tests for static UI)

- [ ] Step 1: `npm install` RED-equivalent = build fails without sources. Step 2: implement pages against the Task 4 API contracts exactly (field names from DTOs). Step 3: `npm run build` PASS. Step 4: commit.

### Task 6: MySQL profile, Docker, docs, final verification

**Files:**
- Create: `backend/src/main/resources/application-mysql.yml`, `docker-compose.yml` (mysql:8.0, db `attendance_db`, port 3306), modify `README.md` (architecture, run instructions for H2 dev + MySQL/docker, seeded admin, API table, project structure, superpowers note), `.gitignore` (target/, node_modules/, dist/, .env)
- Test: full verification — `backend/mvnw test`, `frontend npm run build`, run backend `spring-boot:run` (H2) + curl smoke: login seeded admin → create member → mark → dashboard JSON expected values.

- [ ] Step 1: add profile/compose/README. Step 2: run full suite + smoke test, record exact outputs. Step 3: commit `docs: MySQL profile, docker-compose and run instructions`; push `main`.
