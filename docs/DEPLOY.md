# Deploy: GitHub -> Render (API + face service) -> Vercel (frontend)

## 0. Apply the overlay and test locally
```
bash apply.sh /path/to/academy-management
cd /path/to/academy-management
./gradlew clean test        # or .\gradlew.bat clean test
```
Fix any compile error (usually the base-package rewrite) before pushing.

## 1. Push to GitHub
```
git checkout -b infra-hardening
git add -A
git commit -m "Add caching, load shedding, resilience, observability, Docker/Render/K8s, load test"
git push -u origin infra-hardening
```
Open a PR, wait for the CI check, merge into `main`.
Never commit `.env` files, passwords or keys.

## 2. External MySQL (Render does not host MySQL)
Create a free/cheap MySQL (Aiven, TiDB Cloud, etc.). Get:
`DB_URL=jdbc:mysql://HOST:PORT/DBNAME?sslMode=REQUIRED`, `DB_USERNAME`, `DB_PASSWORD`.
Flyway creates the schema on first start.

## 3. Render
1. Generate secrets locally: `openssl rand -base64 32` -> `ACADEMY_FACE_ENCRYPTION_KEY_BASE64` (store it safely; if lost, enrolled face templates are unreadable).
2. Dashboard -> New -> Blueprint -> select the repo (reads `render.yaml`). It creates: `academy-api` (web, Docker), `academy-face` (private service), `academy-cache` (Key Value).
3. Fill the prompted env vars: DB_URL, DB_USERNAME, DB_PASSWORD, APP_BOOTSTRAP_ADMIN_LOGIN_ID, APP_BOOTSTRAP_ADMIN_PASSWORD (12+ chars), ACADEMY_FACE_ENCRYPTION_KEY_BASE64, ACADEMY_FACE_SERVICE_URL = `http://academy-face:5001`.
4. Deploy. Check `https://<academy-api>.onrender.com/actuator/health` returns `{"status":"UP"}`, and Swagger at `/swagger-ui/index.html`.
Notes: private services and always-on web services need paid plans; free web services sleep after inactivity.
If you want free-tier only, deploy the face service as a normal web service instead (it is HMAC-protected) and use its public URL.
Check that `face-recognition-service/academy_face_service/run.py` listens on `0.0.0.0` and the `PORT` env var.

## 4. Vercel
1. vercel.com -> Add New -> Project -> import the GitHub repo.
2. Root Directory: `academy-frontend`. Framework: Next.js (auto).
3. Environment variable: `BACKEND_URL = https://<academy-api>.onrender.com` (set it BEFORE the first build; rewrites are read at build time).
4. Deploy. Log in with the bootstrap admin. API calls go to `/api/*` on Vercel, which proxies to Render, so cookies stay first-party and no CORS setup is needed.
5. Changed `BACKEND_URL` later? Redeploy.

## 5. Smoke test
- Login works, dashboard loads, a second page load is faster (cache).
- `/actuator/health/readiness` is UP.
- Hammer login with wrong passwords: you should get 429 with `Retry-After`.

## Kubernetes (optional, OKE/any cluster)
Build and push images, edit `image:` in `deploy/k8s/*.yaml`, create the `academy-secrets` secret (command in the file), then
`kubectl apply -f deploy/k8s/`.
