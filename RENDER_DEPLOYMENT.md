# Render Deployment Guide (AcademiaX Backend)

This guide covers deploying the six Spring Boot microservices (`eureka-server`, `api-gateway`, `auth-service`, `course-service`, `enrollment-service`, `payment-service`) to **Render** using Java 21 multi-stage Docker builds (`-XX:MaxRAMPercentage=55.0`), reusing your existing Render PostgreSQL resource `academiax-db`.

## 1. Paid-Plan & Architecture Requirements

- **Public Web Service:** `academiax-api-gateway` (`api-gateway/Dockerfile`, health check `/health`). Exposes `/api/**` to the frontend and handles CORS via `FRONTEND_URL` / `CORS_ALLOWED_ORIGINS`.
- **Five Private Services (`type: pserv`):** `academiax-eureka-server`, `academiax-auth-service`, `academiax-course-service`, `academiax-enrollment-service`, `academiax-payment-service`.
  - **Paid Plan Requirement:** Render Private Services (`type: pserv`) are **not available on the Free tier** and require a paid Render workspace/plan (`starter` or higher for all 5 private services plus the web service and Postgres).
  - Each Docker image caps JVM heap with `-XX:MaxRAMPercentage=55.0` to stay within 512 MB `starter` container memory alongside Metaspace and Netty buffers; if load increases, upgrade to `standard` (2 GB RAM).
- **Service Discovery:** Eureka clients receive `EUREKA_HOST` and `EUREKA_PORT` dynamically via `fromService` (`academiax-eureka-server`). The 4 private services register using Render's documented `RENDER_DISCOVERY_SERVICE` internal hostname (`EUREKA_PREFER_IP=false`).

## 2. Check Existing Database Region First

1. Open **Render Dashboard -> `academiax-db` -> Info / Settings** and check its **Region** (for example `oregon`, `ohio`, `virginia`, `frankfurt`, or `singapore`).
2. Before syncing [render.yaml](render.yaml), update `region:` on all six services in [render.yaml](render.yaml) if `academiax-db` is not in `oregon`. Private networking and internal PostgreSQL connections require all services and `academiax-db` to be in the same region.

## 3. Reusing `academiax-db` Without Creating a Duplicate Database

Render Blueprints (`fromDatabase`) can only link databases declared under `databases:` in the same `render.yaml`, and declaring an existing manually created DB without its exact original `plan`, `region`, `databaseName`, and `user` risks duplicate creation or state conflicts.

To safely reuse `academiax-db`:

1. Keep `databases:` omitted in [render.yaml](render.yaml) (no duplicate DB is created).
2. In **Render Dashboard -> `academiax-db` -> Info -> Internal Database URL**, copy its **Hostname**, **Port** (`5432`), **Username**, and **Password**.
3. Enter those four values (`DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD`) once into a Render **Environment Group** (or directly in the Environment tab of `academiax-auth-service`, `academiax-course-service`, `academiax-enrollment-service`, and `academiax-payment-service`).
4. Before the 4 domain services start cleanly, connect once to `academiax-db` (using its External Database URL) and create the four separate databases non-destructively:

```sql
CREATE DATABASE auth_db;
CREATE DATABASE course_db;
CREATE DATABASE enrollment_db;
CREATE DATABASE payment_db;
```

- Hibernate (`spring.jpa.hibernate.ddl-auto: update`) initializes `users`, `courses`, `enrollments`, `payments`, and `payment_audit_logs` automatically.
- `DB_SSLMODE=require` is pre-configured in [render.yaml](render.yaml) for Render PostgreSQL (local defaults keep `sslmode=disable` and port `5433`).

## 4. Shared `JWT_SECRET` & Manual Environment Variables

- **`JWT_SECRET` (Shared Automatically):** `academiax-auth-service` uses `generateValue: true`, and `course-service`, `enrollment-service`, and `payment-service` read the exact same secret via `fromService` (`envVarKey: JWT_SECRET`), avoiding 4 separate manual secret entries.
- **Manual `sync: false` Variables to Set in Render Dashboard:**
  - **All 4 DB services:** `DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD` (from `academiax-db` Internal connection info)
  - **`academiax-api-gateway` & `academiax-auth-service`:** `FRONTEND_URL` = your deployed frontend origin **without a trailing slash** (e.g. `https://academiax-frontend.onrender.com`)
  - **`academiax-auth-service`:**
    - `GOOGLE_CLIENT_ID`
    - `GOOGLE_CLIENT_SECRET`
    - `GOOGLE_REDIRECT_URI` = `https://<your-api-gateway-domain>/api/auth/oauth2/google/callback` (add this exact URI under Google Cloud Console **Authorized redirect URIs**)

## 5. Docker Build Context Note

Every service `<module>/Dockerfile` expects the **backend repository root** as Docker build context (`dockerContext: .` in `render.yaml`).
