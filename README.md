# Langora

Langora is a multilingual website and content management system for language schools and overseas mother-tongue education institutions.

**Status: in development.**

## Tech stack

### Backend (`backend/`)

- **Java 21** source/target bytecode; runs on **JDK 25** or as a **GraalVM Native Image** (GraalVM CE 25.0.2, `-Pnative` Maven profile with `-march=native` and `-O3`)
- **Spring Boot 4.2.0** with Spring MVC on embedded **Tomcat 11**, virtual threads enabled
- **Spring Security** with stateless OAuth2 Resource Server JWT access tokens, rotating HttpOnly refresh-token cookie, and session-bound HMAC CSRF protection
- **PostgreSQL** (Neon in production) with **Flyway** migrations and **jOOQ 3.21** code generation; HikariCP connection pool with a **Resilience4j** bulkhead guarding database access
- **Caffeine** / **Redis** (Spring Data Redis) dual-backend stores with graceful fallback for public-content caching, fixed-window rate-limit counters, and login-attempt counters
- Annotation-driven per-IP / principal / session rate limiting (`@RateLimited`), plus **Cloudflare Turnstile** CAPTCHA and login attempt throttling
- **Jackson 3**, Bean Validation, **JSpecify** nullness annotations, **Lombok**, and **springdoc-openapi 3.1**
- Maven wrapper, **JUnit 5**, Spring Boot test slices, and **Testcontainers** PostgreSQL integration tests

### Frontend (`frontend/`)

- **Next.js 16.4** (App Router) + **React 19.3** + **TypeScript 5.9** with React Compiler enabled
- **Tailwind CSS v4** (Turbopack loader), **shadcn/ui**, Base UI, Lucide icons
- **next-intl 4** for internationalization, **react-hook-form** + **Zod** for forms/validation, **Zustand** for client state
- **pnpm 12**, ESLint 9, Sharp, and custom scripts for login parallax photo generation/model pruning

### Deployment

- Served behind **Cloudflare** (proxy, Turnstile) and **Cloudflare Tunnel (`cloudflared`)** to the backend on `127.0.0.1:8088` under the `/langora` context path
- Configuration is supplied through environment variables / `.env`

## Project structure

- `backend/` — Spring Boot REST API (Maven)
- `frontend/` — Next.js web application (pnpm)

## Getting started

Backend:

```bash
cd backend
./mvnw spring-boot:run
# or build a GraalVM native binary (requires GraalVM 25):
./mvnw -Pnative native:compile
```

Frontend:

```bash
cd frontend
pnpm install
pnpm dev
```

## License

Apache License 2.0 — see [LICENSE](LICENSE).
