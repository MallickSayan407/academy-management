# Backend changes (all additive except AuthResponse)

Copy these files over your project (same paths). Nothing else was touched.

| File | Why the front end needs it |
|---|---|
| `dto/AuthResponse.java` + `controller/AuthController.java` | Login and `/api/auth/me` now include `passwordChangeRequired`. Without it the UI cannot know to send a user to the forced password-change screen (the backend filter otherwise just answers 403 to everything). |
| `controller/AdminAcademicSessionController.java` | `/api/admin/academic-sessions` – the services existed but had **no controller**, so no semester/group could ever be created through the API. |
| `controller/AdminSemesterController.java` | `/api/admin/semesters` – same gap. |
| `controller/TeacherAcademicGroupController.java` + `service/TeacherAcademicGroupService.java` | `GET /api/teacher/academic-group` and `/students`. Teachers could record attendance but had no way to look up the **enrollment IDs** the attendance API requires. |
| `controller/StaffFaceStatusController.java` | `GET /api/{admin,teacher}/face/status` and `/attendance/history` so the UI can show enrollment state and check-in/out history. |

`AuthResponse` gained a 4th record component – if any of your own tests construct it directly, add the extra boolean argument.

Not compiled here (no JDK/Gradle in my sandbox): run `./gradlew test` once after copying.
