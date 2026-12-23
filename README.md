# DineCentral

A restaurant operations platform for **customers** (menu, cart, checkout, live order tracking), **staff** (clock in/out, kitchen display) and **managers** (attendance, sales, branches).

> Status: **Phase 1**, the storefront MVP: browse by category, search, item pages and a cart, on seeded data (6 categories, 36 items, 2 branches). Features arrive phase by phase (see [Roadmap](#roadmap)).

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
| Menu API | http://localhost:8080/api/menu-items |
| Swagger UI (try the API) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

> **Port already in use?** (On Windows, port 8080 is sometimes reserved by the system.) Set `BACKEND_PORT=8081` in `.env`, restart both commands, and use that port in the URLs above. The frontend picks it up automatically. Same idea for `POSTGRES_HOST_PORT`.

You should see the storefront home page with a search bar, category tiles and a menu loaded from PostgreSQL. The database is created and seeded automatically by Flyway migrations. Stop with `Ctrl+C`; wipe the database with `docker compose down -v`.

## API (read-only so far)

| Endpoint | Description |
|---|---|
| `GET /api/categories` | All categories, in display order |
| `GET /api/menu-items?category=pizza&q=chicken` | Available items; both filters optional |
| `GET /api/menu-items/{id}` | One item, or `404` |
| `GET /api/branches` | The restaurant branches |

## Running without Docker for the backend (faster dev loop)

```bash
docker compose up postgres        # only the database
cd backend && mvn spring-boot:run # backend on your machine (needs JDK 21+)
```

## Tests

```bash
cd backend && mvn test            # JUnit 5 + Mockito + Testcontainers (integration tests need Docker running)
cd frontend && npm test           # Vitest: cart logic, tracking helper, Analytics component
cd frontend && npm run build      # type-checks (tsc) then builds
cd frontend && npm run lint       # oxlint
```

## Project layout

```
DineCentral/
├── backend/          Spring Boot API (controller → service → repository)
│   └── src/main/resources/db/migration/   Flyway SQL migrations (schema + seed)
├── frontend/         React + Vite + TypeScript + Tailwind
├── docs/
│   ├── INTERVIEW_NOTES.md   architecture, flows, trade-offs, glossary
│   └── decisions/           short decision records (why monolith, why Postgres...)
├── docker-compose.yml
└── .env.example
```

## Analytics-ready

The storefront is prepared for an external analytics tracker but does not depend on one. Set `VITE_CLICKSTREAM_URL` in `.env` to load `${VITE_CLICKSTREAM_URL}/tracker.js`; leave it empty and nothing happens. See `docs/decisions/0006-analytics-ready-not-coupled.md`.

## Roadmap

- [x] **Phase 0**: skeleton, Docker Compose, hello endpoint
- [x] **Phase 1**: storefront MVP (menu, search, cart, seed data)
- [ ] Phase 2: auth (JWT, roles), orders, Stripe test checkout
- [ ] Phase 3: live order tracking + kitchen display
- [ ] Phase 4: staff clock in/out, shifts
- [ ] Phase 5: manager dashboard
- [ ] Phase 6: simulated CCTV, multi-branch polish, deployment

## Screenshots

_To add: home page, category page, item page, cart. (Run the app and take them.)_
