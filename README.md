# DineCentral

A restaurant operations platform for **customers** (menu, cart, checkout, live order tracking), **staff** (clock in/out, kitchen display) and **managers** (attendance, sales, branches).

> Status: **Phase 0**, the skeleton. React ↔ Spring Boot ↔ PostgreSQL are wired together. Features arrive phase by phase (see [Roadmap](#roadmap)).

**Stack:** Java 21 · Spring Boot 3 · Spring Data JPA · Flyway · PostgreSQL · React · Vite · TypeScript · Tailwind · Docker Compose

## Quick start

Prerequisites: [Docker Desktop](https://www.docker.com/products/docker-desktop/) (running), Node 20+ (for the frontend dev server).

```bash
# 1. Create your local config (dev-only values, safe defaults)
cp .env.example .env            # Windows PowerShell: Copy-Item .env.example .env

# 2. Start Postgres + backend (first run builds the backend image, ~2-3 min)
docker compose up --build

# 3. In a second terminal, start the frontend
cd frontend
npm install
npm run dev
```

Then open:

| What | URL |
|---|---|
| Storefront (React) | http://localhost:5173 |
| Hello endpoint | http://localhost:8080/api/hello |
| Swagger UI (try the API) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

> **Port already in use?** (On Windows, port 8080 is sometimes reserved by the system.) Set `BACKEND_PORT=8081` in `.env`, restart both commands, and use that port in the URLs above. The frontend picks it up automatically. Same idea for `POSTGRES_HOST_PORT`.

You should see a message **loaded from PostgreSQL** on the home page. Stop with `Ctrl+C`; wipe the database with `docker compose down -v`.

## Running without Docker for the backend (faster dev loop)

```bash
docker compose up postgres        # only the database
cd backend && mvn spring-boot:run # backend on your machine (needs JDK 21+)
```

## Tests

```bash
cd backend && mvn test            # JUnit 5 + Mockito
cd frontend && npm run build      # type-checks (tsc) then builds
```

## Project layout

```
DineCentral/
├── backend/          Spring Boot API (controller → service → repository)
│   └── src/main/resources/db/migration/   Flyway SQL migrations
├── frontend/         React + Vite + TypeScript + Tailwind
├── docs/
│   ├── INTERVIEW_NOTES.md   architecture, flows, trade-offs, glossary
│   └── decisions/           short decision records (why monolith, why Postgres...)
├── docker-compose.yml
└── .env.example
```

## Roadmap

- [x] **Phase 0**: skeleton, Docker Compose, hello endpoint
- [ ] Phase 1: storefront MVP (menu, search, cart, seed data)
- [ ] Phase 2: auth (JWT, roles), orders, Stripe test checkout
- [ ] Phase 3: live order tracking + kitchen display
- [ ] Phase 4: staff clock in/out, shifts
- [ ] Phase 5: manager dashboard
- [ ] Phase 6: simulated CCTV, multi-branch polish, deployment

## Screenshots

_Added once the storefront exists (Phase 1)._
