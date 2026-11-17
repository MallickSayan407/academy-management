# Academy Management – Front end (Next.js)

Next.js 14 (App Router) + React 18, plain JavaScript and CSS, no UI library.
Three role-based portals that map to the Spring Boot roles: **ADMIN**, **TEACHER**, **STUDENT**.

## Run it

```bash
# 1. backend (needs MySQL, and the env vars below the first time)
export APP_BOOTSTRAP_ADMIN_LOGIN_ID=admin
export APP_BOOTSTRAP_ADMIN_PASSWORD='ChangeMe-12chars+'      # >= 12 chars
export ACADEMY_FACE_SERVICE_SECRET='<random 32+ bytes>'       # same value for the face service
export ACADEMY_FACE_ENCRYPTION_KEY_BASE64='<base64 of 32 random bytes>'
./gradlew bootRun                                              # http://localhost:8080

# 2. face service (only needed for face attendance)
cd face-recognition-service && python -m academy_face_service.run   # :5001

# 3. front end
cd academy-frontend
npm install
cp .env.example .env.local      # BACKEND_URL=http://localhost:8080
npm run dev                     # http://localhost:3000
```

Log in with the bootstrap admin. On first login of any account that has
`passwordChangeRequired`, the app forces the change-password screen.

## How it talks to the backend

* `next.config.js` **proxies `/api/*` to Spring Boot**, so the browser sees a single origin.
  The backend has no CORS config – none is needed with this setup.
* Auth is the backend's **session cookie (JSESSIONID)** + **CSRF token**:
  `lib/api.js` fetches `/api/auth/csrf`, sends it as `X-CSRF-TOKEN` on every write,
  re-fetches it after login (the session is replaced on login), and retries once on a stale token.
* Role routing/guards live in `components/Shell.js` (wrong role → redirected to its own portal).

## Pages

| Portal | Pages |
|---|---|
| Admin | Dashboard, Departments, Sessions & Semesters, Subjects, Teachers (+link login), Students (search/CRUD), Academic Groups (class teacher + subject offerings), Enrollments (+ progression results), User Accounts (create / link / reset password), Attendance (correct), Assignments (view submissions), Leave (read-only), Face attendance |
| Teacher | Dashboard, My Class, Student Attendance (record + history), Assignments (create/edit/publish/close/grade), Leave review, My Subjects, Face attendance |
| Student | Dashboard, My Attendance, Assignments (submit + view grades), My Subjects, Leave requests (apply/cancel), Profile |

## Face recognition notes

* Face enrollment/scan is for **staff (ADMIN and TEACHER) only** – that is how the backend is built.
  Students have no face endpoints.
* `components/FaceCamera.js` uses `getUserMedia` (needs **HTTPS or localhost**), shrinks the frame to 640 px
  JPEG and sends **raw base64 without the `data:` prefix**, as the API requires.
* First scan of the day = check-in, second = check-out.
* The face service has no liveness detection (see its README) – a printed photo may pass.

## Project layout

```
app/            routes (login, change-password, admin/*, teacher/*, student/*)
components/     Shell (guard + sidebar), ui (tables, modals, forms, toasts), FacePanel, FaceCamera, SubmissionsView
lib/            api.js (fetch + CSRF), auth.js (context), format.js, data.js
```
