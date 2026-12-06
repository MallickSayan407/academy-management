// Usage (backend running with SPRING_PROFILES_ACTIVE=infra,bench):
//   k6 run -e BASE=http://localhost:8080 -e ENDPOINT=slow   loadtest/k6.js   # baseline
//   k6 run -e BASE=http://localhost:8080 -e ENDPOINT=cached loadtest/k6.js   # with cache + single-flight
// Compare p95, req/s and upstream calls (GET /actuator/prometheus -> academy_bench_upstream_calls_total).
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE || 'http://localhost:8080';
const ENDPOINT = __ENV.ENDPOINT || 'cached';
const USERS = parseInt(__ENV.USERS || '500');

export const options = {
  stages: [
    { duration: '20s', target: USERS },
    { duration: '60s', target: USERS },
    { duration: '10s', target: 0 },
  ],
  thresholds: { http_req_failed: ['rate<0.5'] },
  summaryTrendStats: ['avg', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

export default function () {
  // skewed key popularity: a few hot keys, long tail of cold ones
  const k = Math.floor(Math.pow(Math.random(), 3) * 50);
  const res = http.get(`${BASE}/bench/${ENDPOINT}?k=${k}`);
  check(res, { 'ok or shed': (r) => r.status === 200 || r.status === 503 || r.status === 429 });
}
