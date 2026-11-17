# Academy Management System

A full-stack, role-based academic management platform designed to manage institutional administration, departments, academic sessions, semesters, student enrollment, teaching responsibilities, attendance, assignments, leave requests, and staff attendance through face recognition.

The application is organized around three user authorities — **ADMIN**, **TEACHER**, and **STUDENT** — with a Spring Boot REST API, a Next.js web application, a MySQL relational database, and a separately secured Python face-processing service.

---

## Table of Contents

1. [Project Description](#1-project-description)
2. [Project Architecture](#2-project-architecture)
3. [Entity Description](#3-entity-description)
4. [Entity Architecture](#4-entity-architecture)
5. [Entity Relationships](#5-entity-relationships)
6. [Authority Structure](#6-authority-structure)
7. [Database Structure](#7-database-structure)
8. [JUnit and Python Tests](#8-junit-and-python-tests)
9. [Face Recognition System](#9-face-recognition-system)
10. [Technology Stack](#10-technology-stack)
11. [Project Setup](#11-project-setup)
12. [Author](#12-author)

---

## 1. Project Description

Academy Management System is designed to digitize and organize the major academic and administrative activities of a college or educational institution.

It provides separate dashboards and access permissions for administrators, teachers, and students. The system uses a department-and-semester-based academic group model to organize students and teaching responsibilities.

### Main Features

- **User authentication and authorization:** Session-based authentication, role-based access control, CSRF protection, BCrypt password hashing, and controlled password-change workflows.
- **Department management:** Create and manage academic departments.
- **Academic session and semester management:** Maintain academic sessions, semester schedules, and active academic periods.
- **Academic group management:** Organize an academic group using a department and semester combination, with a designated class teacher.
- **Student management:** Maintain student profiles and link student records to login accounts.
- **Teacher management:** Maintain teacher profiles and link teacher records to login accounts.
- **Student enrollment:** Enroll students into academic groups and track enrollment status.
- **Academic progression:** Record student academic outcomes such as promotion, failure, or repetition.
- **Subject management:** Maintain subjects and assign subject offerings to academic groups and teachers.
- **Student attendance:** Allow teachers to record and review student attendance manually.
- **Assignment management:** Create, publish, update, and close assignments; receive student submissions; manage multiple attempts; and record marks and feedback.
- **Leave management:** Allow students to apply for leave and teachers to review requests.
- **Staff face attendance:** Provide face-based enrollment, verification, check-in, and check-out for administrators and teachers.
- **Dashboards:** Provide role-specific views of relevant academic and administrative information.

### Important Attendance Rule

Face recognition is **not used for student attendance**. Student attendance is recorded manually by the teacher. Face recognition is a separate staff-attendance feature for ADMIN and TEACHER accounts only.

---

## 2. Project Architecture

The system follows a layered backend architecture and a separate frontend application. Face processing is isolated in an internal Python service.

### High-Level Architecture

```mermaid
flowchart TB
    U[Users]
    subgraph FE["Frontend - Next.js / React"]
        A[Admin Portal]
        T[Teacher Portal]
        S[Student Portal]
        UI[Shared UI Components]
    end

    subgraph BE["Backend - Spring Boot REST API"]
        C[Controllers]
        SEC[Spring Security]
        SV[Service Layer]
        R[Repository Layer]
        DTO[DTOs and Validation]
    end

    DB[(MySQL Database)]
    subgraph FS["Internal Face Recognition Service"]
        API[Flask API]
        AUTH[HMAC Request Authentication]
        CV[OpenCV YuNet + SFace]
    end

    U --> FE
    FE -->|HTTP API / session cookie / CSRF| SEC
    SEC --> C
    C --> DTO
    C --> SV
    SV --> R
    R --> DB
    SV -->|Authenticated internal requests| API
    API --> AUTH
    AUTH --> CV
```

### Backend Layer Architecture

The Java backend is organized into the following responsibilities:

| Layer / Package | Responsibility |
|---|---|
| `controller` | REST endpoints, request handling, and role-specific API entry points |
| `service` | Business rules, validation, workflows, and transactional operations |
| `repository` | Database access through Spring Data JPA |
| `entity` | JPA entities, enums, and persistent domain models |
| `dto` | Request and response objects used by the API |
| `exception` | Application exceptions and centralized error handling |
| `security` | Authentication, authorization, security filters, and password-change enforcement |
| `config` | Application configuration, bootstrap initialization, API documentation, and face-service properties |

### Frontend Architecture

The frontend uses the Next.js App Router and provides three separate role-based portals.

```text
academy-frontend/
├── app/
│   ├── admin/          # Administrator pages
│   ├── teacher/        # Teacher pages
│   ├── student/        # Student pages
│   ├── login/
│   └── change-password/
├── components/         # Shared layouts, UI, face camera and submission components
└── lib/                # API client, authentication, data and formatting utilities
```

The frontend proxies `/api/*` requests to the Spring Boot backend. Authentication uses the backend session cookie (`JSESSIONID`) and CSRF tokens.

### Face Service Architecture

The face-recognition service is an independent internal service. It processes face images and returns embeddings or comparison results. It does not connect directly to the Academy database or write attendance records.

Spring Boot remains responsible for user authentication, authorization, encrypted template storage, attendance workflow, and database updates.

---

## 3. Entity Description

The backend contains **19 JPA entity classes** representing the persistent domain model.

| Entity | Description |
|---|---|
| `UserAccount` | Stores login ID, BCrypt password hash, role, enabled status, password-change requirement, and account timestamps. Can be linked to a student or teacher profile. |
| `Student` | Stores student profile information such as name, email, phone, and department association. |
| `Teacher` | Stores teacher profile information, contact details, qualification, joining date, subject information, and department association. |
| `Department` | Represents an academic department and its code, name, and active status. |
| `AcademicSession` | Represents an academic session with a name, start date, end date, and active status. |
| `Semester` | Represents a semester belonging to an academic session, including its number, name, dates, and active status. |
| `AcademicGroup` | Represents a department-and-semester combination. It can have one designated class teacher. |
| `StudentEnrollment` | Connects a student to an academic group and stores enrollment date and enrollment status. |
| `StudentAcademicProgression` | Stores the academic progression result for an enrollment, such as PROMOTED, FAILED, or REPEAT. |
| `Subject` | Stores subject code, name, description, and active status. |
| `AcademicGroupSubject` | Represents a subject offering for an academic group and the teacher assigned to teach it. |
| `Attendance` | Stores manually recorded student attendance, including date, status, remarks, and recording information. |
| `Assignment` | Stores assignment details, academic group, teacher, optional subject offering, due date, marks, attempt limit, and status. |
| `AssignmentSubmission` | Represents a student's submission record for an assignment and enrollment. |
| `AssignmentSubmissionAttempt` | Stores individual submission attempts, submitted content, timestamps, late status, grading information, marks, and feedback. |
| `LeaveRequest` | Stores a student's leave request, date range, reason, status, reviewer, and review information. |
| `StaffFaceProfile` | Stores an encrypted face embedding associated with a staff user account and its enrollment/active status. |
| `StaffAttendance` | Stores staff attendance date, check-in time, and optional check-out time. |
| `AcademicActivationLock` | Represents the database-backed lock used to coordinate academic activation operations. |

### Enum Types

The entity package also defines enum types for controlled domain values, including:

- `Role` — `ADMIN`, `TEACHER`, `STUDENT`
- `AttendanceStatus` — `ABSENT`, `LATE`, `LEAVE`, `PRESENT`
- `AssignmentStatus` — `DRAFT`, `PUBLISHED`, `CLOSED`
- `AssignmentSubmissionAttemptStatus` — `SUBMITTED`, `LATE`, `GRADED`
- `LeaveRequestStatus` — `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`
- `StudentEnrollmentStatus` — `ACTIVE`, `COMPLETED`, `WITHDRAWN`
- `AcademicProgressionResult` — `PROMOTED`, `FAILED`, `REPEAT`

---

## 4. Entity Architecture

The domain model is organized into functional groups.

| Functional Group | Main Entities | Purpose |
|---|---|---|
| Identity and access | `UserAccount`, `Role` | Authentication, account status, and authority assignment |
| People | `Student`, `Teacher`, `Department` | Student, teacher, and department records |
| Academic calendar | `AcademicSession`, `Semester`, `AcademicActivationLock` | Academic periods and controlled activation |
| Academic organization | `AcademicGroup`, `StudentEnrollment`, `StudentAcademicProgression` | Department-semester groups, student placement, and progression |
| Subject allocation | `Subject`, `AcademicGroupSubject` | Subject catalog and teacher allocation |
| Student attendance | `Attendance`, `AttendanceStatus` | Manual attendance records for enrolled students |
| Assignments | `Assignment`, `AssignmentSubmission`, `AssignmentSubmissionAttempt` | Assignment lifecycle, submissions, attempts, and grading |
| Leave workflow | `LeaveRequest`, `LeaveRequestStatus` | Student leave applications and teacher review |
| Staff face attendance | `StaffFaceProfile`, `StaffAttendance` | Staff face enrollment and daily check-in/check-out |

### Academic Group Model

An academic group is defined by the combination of:

- One department
- One semester
- An optional designated class teacher

The database enforces uniqueness for the department-and-semester combination and for the class-teacher assignment. Consequently, a teacher can be designated as class teacher for at most one academic group at a time under this model.

Students are associated with academic groups through `StudentEnrollment`, rather than by storing a direct academic-group reference in the student profile.

---

## 5. Entity Relationships

The following diagram summarizes the principal entity relationships represented in the JPA mappings and database migrations.

```mermaid
erDiagram
    DEPARTMENTS ||--o{ TEACHERS : has
    DEPARTMENTS ||--o{ ACADEMIC_GROUPS : organizes
    ACADEMIC_SESSIONS ||--o{ SEMESTERS : contains
    SEMESTERS ||--o{ ACADEMIC_GROUPS : defines
    TEACHERS o|--o| ACADEMIC_GROUPS : class_teacher

    STUDENTS ||--o{ STUDENT_ENROLLMENTS : has
    ACADEMIC_GROUPS ||--o{ STUDENT_ENROLLMENTS : contains
    STUDENT_ENROLLMENTS ||--o| STUDENT_ACADEMIC_PROGRESSIONS : progression

    ACADEMIC_GROUPS ||--o{ ACADEMIC_GROUP_SUBJECTS : offers
    SUBJECTS ||--o{ ACADEMIC_GROUP_SUBJECTS : included
    TEACHERS ||--o{ ACADEMIC_GROUP_SUBJECTS : teaches

    ACADEMIC_GROUPS ||--o{ ASSIGNMENTS : receives
    TEACHERS ||--o{ ASSIGNMENTS : creates
    ACADEMIC_GROUP_SUBJECTS o|--o{ ASSIGNMENTS : subject_offering
    ASSIGNMENTS ||--o{ ASSIGNMENT_SUBMISSIONS : has
    STUDENT_ENROLLMENTS ||--o{ ASSIGNMENT_SUBMISSIONS : submits
    ASSIGNMENT_SUBMISSIONS ||--o{ ASSIGNMENT_SUBMISSION_ATTEMPTS : contains
    TEACHERS o|--o{ ASSIGNMENT_SUBMISSION_ATTEMPTS : grades

    STUDENTS ||--o{ ATTENDANCE : attendance
    STUDENT_ENROLLMENTS o|--o{ ATTENDANCE : enrollment_context

    STUDENT_ENROLLMENTS ||--o{ LEAVE_REQUESTS : requests
    TEACHERS o|--o{ LEAVE_REQUESTS : reviews

    STUDENTS o|--o| USER_ACCOUNTS : account
    TEACHERS o|--o| USER_ACCOUNTS : account
    USER_ACCOUNTS ||--o| STAFF_FACE_PROFILES : face_profile
    USER_ACCOUNTS ||--o{ STAFF_ATTENDANCE : staff_attendance
```

### Relationship Summary

1. A department can contain multiple teachers and academic groups.
2. An academic session contains multiple semesters.
3. A semester can be used by multiple department-specific academic groups.
4. Each academic group belongs to one department and one semester.
5. An academic group can have a designated class teacher; the unique database constraint prevents the same teacher from being assigned as class teacher to multiple groups.
6. A student can have multiple historical enrollment records, while the database constraint permits only one ACTIVE enrollment per student.
7. An enrollment can have one academic progression record.
8. An academic group can offer multiple subjects through `AcademicGroupSubject`; each offering is assigned to a teacher.
9. An assignment belongs to an academic group and a teacher, and may reference a subject offering.
10. An assignment has submission records; each submission can contain multiple attempts.
11. Student attendance is linked to the student and, when available, the relevant enrollment. A composite foreign-key constraint ensures the enrollment and student references are consistent.
12. Leave requests belong to student enrollments and can be reviewed by teachers.
13. A user account can be linked to a student or teacher profile. The corresponding student and teacher account links are individually unique.
14. Staff face profiles and staff attendance records are associated with user accounts.

---

## 6. Authority Structure

The application has three authorities:

- `ADMIN`
- `TEACHER`
- `STUDENT`

Spring Security protects the API using role-based authorization.

### Authority Hierarchy and Responsibilities

```mermaid
flowchart TB
    ADMIN[ADMIN]
    TEACHER[TEACHER]
    STUDENT[STUDENT]

    ADMIN --> A1[Institution and account administration]
    ADMIN --> A2[Departments, sessions, semesters and groups]
    ADMIN --> A3[Student and teacher management]
    ADMIN --> A4[Enrollment, subjects and academic progression]
    ADMIN --> A5[Administrative attendance and face attendance]

    TEACHER --> T1[Assigned class and student information]
    TEACHER --> T2[Manual student attendance]
    TEACHER --> T3[Assignments and grading]
    TEACHER --> T4[Leave request review]
    TEACHER --> T5[Assigned subjects and staff face attendance]

    STUDENT --> S1[Personal profile and dashboard]
    STUDENT --> S2[Attendance history]
    STUDENT --> S3[Assignments and submissions]
    STUDENT --> S4[Subjects and leave requests]
```

### ADMIN

The administrator manages institutional configuration and administrative operations.

Main responsibilities include:

- Manage departments, academic sessions, semesters, and academic groups.
- Manage student and teacher profiles.
- Create and link user accounts.
- Manage enrollments and academic progression.
- Manage subjects and academic group subject offerings.
- View and correct student attendance.
- View assignment information and submissions.
- Access administrative leave information.
- Manage staff face enrollment and staff attendance.

### TEACHER

Teachers work within their assigned academic responsibilities.

Main responsibilities include:

- View their assigned class and relevant student information.
- Record and review student attendance manually.
- Create, edit, publish, close, and grade assignments.
- Review student leave requests.
- View assigned subjects.
- Use face recognition for their own staff attendance.

Teacher access is scoped by the backend to the relevant assigned group, subject, or operation. A teacher's class-teacher assignment is constrained by the academic-group model.

### STUDENT

Students have access to their own academic information and permitted student workflows.

Main responsibilities include:

- View their dashboard and profile.
- View attendance history.
- View assignments and submit work.
- View submission attempts, marks, and feedback.
- View their subjects.
- Apply for or cancel leave requests according to the implemented workflow.

Students cannot access administrator or teacher management APIs and do not use face recognition for attendance.

### Security Implementation

- Spring Security role-based endpoint protection.
- Session-based authentication using `JSESSIONID`.
- CSRF protection for state-changing requests.
- BCrypt password hashing.
- Password-change-required filter and workflow.
- Centralized authentication and access-denied handling.
- Bootstrap administrator creation through environment-provided credentials.

---

## 7. Database Structure

The application uses **MySQL** with **Spring Data JPA/Hibernate** for persistence and **Flyway** for version-controlled schema migrations.

Hibernate schema auto-generation is disabled (`spring.jpa.hibernate.ddl-auto=none`). Database structure is maintained through migration scripts under:

```text
src/main/resources/db/migration/
```

The project contains 16 migration scripts, from `V1` through `V16`.

### Database Tables

| Table | Purpose |
|---|---|
| `students` | Student profile records |
| `teachers` | Teacher profile records |
| `departments` | Department master data |
| `user_accounts` | Login credentials, roles, and account status |
| `academic_sessions` | Academic session definitions |
| `semesters` | Semester definitions within academic sessions |
| `academic_groups` | Department-semester groups and class-teacher assignment |
| `student_enrollments` | Student enrollment and enrollment status |
| `student_academic_progressions` | Academic progression outcomes |
| `subjects` | Subject master data |
| `academic_group_subjects` | Subject offerings and assigned teachers |
| `attendance` | Manually recorded student attendance |
| `assignments` | Assignment definitions and configuration |
| `assignment_submissions` | Student submission records |
| `assignment_submission_attempts` | Individual attempts, grading, and feedback |
| `leave_requests` | Student leave applications and review information |
| `staff_face_profiles` | Encrypted staff face embeddings |
| `staff_attendance` | Staff check-in and check-out records |
| `academic_activation_lock` | Database-backed academic activation coordination |

### Important Database Constraints

- Unique login IDs in `user_accounts`.
- Unique student email and teacher email.
- Unique department codes.
- Unique semester number within an academic session.
- Unique department-and-semester combination in `academic_groups`.
- Unique class-teacher assignment in `academic_groups`.
- At most one ACTIVE enrollment per student, enforced using a generated column and unique index.
- Unique subject offering for a given academic group and subject.
- Unique student attendance per date.
- Enrollment/student consistency enforced by a composite foreign key.
- Unique assignment submission per assignment and student enrollment.
- Unique attempt number within a submission.
- Positive assignment attempt limit, with a default of **3 attempts**.
- Valid date ranges and workflow-state constraints for leave requests.
- Unique staff face profile per user account.
- Unique staff attendance per user account and date.
- Staff check-out cannot be earlier than check-in.

### Flyway Migration History

| Migration | Purpose |
|---|---|
| `V1` | Initial student, user-account, and attendance schema |
| `V2` | Teacher records and teacher account association |
| `V3` | Departments and department associations |
| `V4` | Academic sessions and semesters |
| `V5` | Academic groups |
| `V6` | Student enrollments |
| `V7` | Student academic progression |
| `V8` | Assignment and submission management |
| `V9` | Link attendance to student enrollments |
| `V10` | Enforce active academic session and semester rules |
| `V11` | Academic activation lock |
| `V12` | Subject management and academic group subject offerings |
| `V13` | Assignment attempt limits and late-submission tracking |
| `V14` | Leave management |
| `V15` | Staff face profiles and staff attendance |
| `V16` | Enforce attendance enrollment/student consistency |

---

## 8. JUnit and Python Tests

The backend uses **JUnit 5 through Spring Boot Starter Test**, with Spring Security Test and H2 available for test execution.

### Backend Test Coverage

The uploaded source archive contains:

- **56 Java test classes**
- **669 occurrences of `@Test`, `@ParameterizedTest`, or `@RepeatedTest` annotations**

These are source-level counts from the uploaded archive, not a claim that all tests were executed successfully in this inspection.

Test coverage is organized around:

| Test Area | Examples |
|---|---|
| Controller tests | Admin, teacher, student, authentication, attendance, assignment, leave, and face endpoints |
| Service tests | Academic groups, sessions, semesters, departments, enrollments, progression, assignments, attendance, subjects, leave, and account workflows |
| Repository tests | Student, attendance, and academic-group repository behavior |
| Security tests | Password-change-required filter and authorization workflows |
| Exception tests | Global exception handling |
| Face integration tests | Embedding encryption, face-service client, enrollment, verification, and staff attendance transactions |
| Password workflow tests | Password verification, password changes, and integration workflows |

### Backend Test Command

On Windows PowerShell:

```powershell
.\gradlew.bat test
```

On Linux/macOS:

```bash
./gradlew test
```

To clean and execute the backend tests:

```powershell
.\gradlew.bat clean test
```

### Face Service Tests

The Python face service contains **8 test methods** in `test_service.py`.

Run them from the face service directory after installing the required test dependencies:

```bash
python -m pytest academy_face_service/tests/
```

The test-source count does not itself establish a passing test result. Execute the commands in the target environment to verify the current test status.

---

## 9. Face Recognition System

The project integrates a dedicated Python face-processing service for **administrator and teacher attendance only**.

### Face Recognition Technology

- **OpenCV:** Image processing and face-recognition pipeline.
- **YuNet:** Face detection.
- **SFace:** Face alignment and feature/embedding extraction.
- **ONNX:** Model format used by the YuNet and SFace model files.
- **Flask:** Internal Python HTTP service.
- **NumPy:** Numerical operations on face embeddings.
- **HMAC-SHA256:** Authentication of internal service requests.

### Face Recognition Workflow

```mermaid
flowchart TD
    A[Admin or Teacher opens face attendance] --> B[Frontend captures camera image]
    B --> C[Spring Boot authenticates account and checks role]
    C --> D[Spring Boot sends signed request to internal face service]
    D --> E[Flask verifies HMAC request]
    E --> F[OpenCV YuNet detects face]
    F --> G[OpenCV SFace extracts 128-dimensional embedding]
    G --> H[Spring Boot encrypts and stores enrollment template]
    H --> I[Later attendance scan]
    I --> J[Face service compares scan with supplied template]
    J --> K[Spring Boot evaluates result and attendance workflow]
    K --> L[Staff attendance saved in MySQL]
```

### Enrollment and Verification

1. The frontend captures a staff face image using the browser camera.
2. Spring Boot verifies the authenticated user and the permitted staff role.
3. Spring Boot communicates with the internal face service using authenticated requests.
4. The Python service verifies HMAC headers before processing internal requests.
5. YuNet detects the face and SFace generates a normalized 128-dimensional embedding.
6. Spring Boot encrypts and stores the face embedding.
7. During verification, the backend supplies the stored template to the face service.
8. The service compares the newly extracted embedding with the supplied template and returns a similarity score and match result.
9. Spring Boot owns the final attendance decision and writes the staff attendance record.

### Internal Face Service Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/health` | Basic service health check |
| `POST` | `/internal/v1/face/extract` | Extract a face embedding |
| `POST` | `/internal/v1/face/verify` | Compare a captured face against a supplied template |

Internal processing endpoints require the following HMAC headers:

- `X-Academy-Timestamp`
- `X-Academy-Nonce`
- `X-Academy-Signature`

### Face Recognition Security and Limitations

- The face service does not access the Academy database.
- The face service does not store face templates.
- The face service does not create or update attendance records.
- Face embeddings are encrypted by the Spring Boot backend before database storage.
- Internal requests are authenticated using HMAC-SHA256.
- The service is intended to remain private and should not be publicly exposed.
- The current implementation does **not** provide liveness detection. It does not claim to prevent printed-photo or screen-replay presentation attacks.
- The configured face-match threshold is provisional and requires validation with representative samples before production use.

---

## 10. Technology Stack

### Backend

| Technology | Usage |
|---|---|
| Java 21 | Backend programming language |
| Spring Boot 3.5.5 | Application framework |
| Spring Web | REST API development |
| Spring Data JPA | Persistence and repository abstraction |
| Hibernate | ORM implementation |
| Spring Security | Authentication and authorization |
| Jakarta Bean Validation | Request and data validation |
| BCrypt | Password hashing |
| Gradle | Build and dependency management |
| Flyway | Database schema migrations |
| Springdoc OpenAPI 2.8.13 | API documentation and Swagger UI |
| Lombok | Java boilerplate reduction |

### Frontend

| Technology | Usage |
|---|---|
| Next.js 14.2.15 | Frontend framework |
| React 18.3.1 | Component-based user interface |
| JavaScript | Frontend programming language |
| CSS | Styling and responsive layouts |
| Next.js App Router | Role-based application routing |

### Database

| Technology | Usage |
|---|---|
| MySQL | Relational database |
| H2 | Backend test database |
| Flyway | Version-controlled schema management |

### Face Recognition Service

| Technology | Usage |
|---|---|
| Python | Face-service programming language |
| Flask | Internal HTTP API |
| OpenCV | Computer vision |
| YuNet | Face detection |
| SFace | Face embedding extraction and comparison |
| ONNX | Face model files |
| NumPy | Numerical processing |
| HMAC-SHA256 | Internal request authentication |

### Testing

- JUnit 5
- Spring Boot Test
- Spring Security Test
- H2
- pytest (for the Python face service)

---

## 11. Project Setup

### Prerequisites

Install the following tools:

- Java 21
- MySQL
- Node.js and npm
- Python 3
- Git

### A. Backend Configuration

Configure the database and environment variables before starting the backend.

The application reads the following configuration:

| Environment Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL for MySQL; default is `jdbc:mysql://localhost:3306/student_management` |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `APP_BOOTSTRAP_ADMIN_LOGIN_ID` | Initial administrator login ID |
| `APP_BOOTSTRAP_ADMIN_PASSWORD` | Initial administrator password; at least 12 characters |
| `ACADEMY_FACE_SERVICE_URL` | Internal face-service URL; default is `http://127.0.0.1:5001` |
| `ACADEMY_FACE_SERVICE_SECRET` | Shared HMAC secret for backend and face service |
| `ACADEMY_FACE_ENCRYPTION_KEY_BASE64` | Base64-encoded 32-byte key for face-embedding encryption |

Do not commit real passwords, API secrets, or encryption keys to GitHub.

Create the MySQL database:

```sql
CREATE DATABASE student_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;
```

Configure the environment variables in your operating system or local environment. Then run:

```powershell
.\gradlew.bat bootRun
```

Backend base URL:

```text
http://localhost:8080
```

Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI JSON:

```text
http://localhost:8080/v3/api-docs
```

Flyway manages the database schema through the migration scripts.

### B. Face Recognition Service

Move to the face service's parent directory:

```powershell
cd face-recognition-service
```

Create and activate a Python virtual environment, install the service dependencies, configure the shared service secret, and start the service:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r academy_face_service/requirements.txt
python -m academy_face_service.run
```

The service listens on port `5001` by default.

Health endpoint:

```text
http://127.0.0.1:5001/health
```

The backend and face service must use the same `ACADEMY_FACE_SERVICE_SECRET`.

### C. Frontend

Move to the frontend directory:

```powershell
cd academy-frontend
```

Install dependencies:

```powershell
npm install
```

Create a local environment file based on `.env.example`:

```text
BACKEND_URL=http://localhost:8080
```

Start the development server:

```powershell
npm run dev
```

Frontend URL:

```text
http://localhost:3000
```

For a production build:

```powershell
npm run build
npm run start
```

### Application Startup Order

1. Start MySQL.
2. Start the Spring Boot backend.
3. Start the Python face service when staff face attendance is required.
4. Start the Next.js frontend.

---

## 12. Author

**Subrata Mallick**

Java Full-Stack Developer

---

*Academy Management System — A role-based academic administration platform built with Java, Spring Boot, React/Next.js, MySQL, and Python-based face recognition.*
