# Wiring the new components into your existing code

## 1. Cache read-mostly data (departments, subjects, sessions, semesters)
```java
List<DepartmentDto> list = tieredCache.get("departments:all",
        new TypeReference<List<DepartmentDto>>() {}, Duration.ofMinutes(5),
        () -> departmentService.listAll());
```
Invalidate on every write: `tieredCache.invalidate("departments:all");`
Never cache data that differs per user/role under a shared key. Put the user/role in the key.

## 2. Protect the face-service client
Find the class that calls the Python service (search for `ACADEMY_FACE_SERVICE_URL` / `face.service`).
```java
return resilientCall.call("face-verify", () -> faceClient.verify(image, template));
```
Also set HTTP timeouts on that client (connect 1s, read 3-5s). Retries without timeouts do not help.

## 3. Brownout (drop optional work under load)
```java
if (!loadMonitor.isBrownout()) { dto.setTrends(computeTrends()); }
```
Good candidates: dashboard aggregates, "recent activity" widgets, enrichment calls.

## 4. Endpoints added
- `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` (public)
- `/actuator/prometheus` (behind your auth, unless `academy.metrics.public=true`)
- Metrics: `academy_cache_total`, `academy_shed_total`, `academy_ratelimited_total`,
  `academy_admission_inflight`, `academy_brownout`, `resilience4j_circuitbreaker_*`

## 5. Spring Security notes
New filter chains only match `/actuator/health/**`, optionally `/actuator/prometheus`, and (profile `bench`) `/bench/**`.
Your existing chain is untouched. If you have a `@Component` servlet filter that rejects unauthenticated
requests before Spring Security runs, exclude `/actuator/health`.

## 6. Reproducible benchmark
```
SPRING_PROFILES_ACTIVE=infra,bench ./gradlew bootRun     # needs MySQL as usual
k6 run -e ENDPOINT=slow   loadtest/k6.js
k6 run -e ENDPOINT=cached loadtest/k6.js
```
Record p95, req/s and `academy_bench_upstream_calls_total` for both runs. Only quote numbers you measured.
