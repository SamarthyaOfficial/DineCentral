# DineCentral

A restaurant operations platform for **customers** (menu, cart, checkout, live order tracking), **staff** (clock in/out, kitchen display) and **managers** (attendance, sales, branches).

> Status: **Phase 3**: smart mood search ("spicy", "sugar rush", "chatpata"), plus: a "Who are you?" front door with role-based interfaces, dark/light mode, veg filter, dish art, plus: browse and search the menu, sign up / log in (JWT, roles), place orders priced by the server, pay (Stripe test mode or a built-in mock) and see order history. Features arrive phase by phase (see [Roadmap](#roadmap)).

**Stack:** Java 21 · Spring Boot 3 · Spring Data JPA · Flyway · PostgreSQL + pgvector · local embedding model (ONNX) · React · Vite · TypeScript · Tailwind · Docker Compose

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
| Start page, "Who are you?" (React) | http://localhost:5173 |
| Menu API | http://localhost:8080/api/menu-items |
| Swagger UI (try the API) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

> **Port already in use?** (On Windows, port 8080 is sometimes reserved by the system.) Set `BACKEND_PORT=8081` in `.env`, restart both commands, and use that port in the URLs above. The frontend picks it up automatically. Same idea for `POSTGRES_HOST_PORT`.

You should see the storefront home page with a search bar, category tiles and a menu loaded from PostgreSQL. The database is created and seeded automatically by Flyway migrations. Stop with `Ctrl+C`; wipe the database with `docker compose down -v`.

## Demo accounts

Created automatically on startup (disable with `APP_SEED_DEMO_USERS=false`). Password for all: `Password123!`

| Email | Role |
|---|---|
| `customer@dinecentral.local` | CUSTOMER |
| `kitchen@dinecentral.local` | KITCHEN (Downtown branch) |
| `staff@dinecentral.local` | STAFF (Downtown branch) |
| `manager@dinecentral.local` | MANAGER |

Pick the matching door on the start page: Customer, Restaurant team (kitchen, staff) or Manager. A wrong door is refused. You can also click **Sign up** at the customer door to create your own customer account.

## Payments: mock by default, Stripe test mode optional

By default `PAYMENT_PROVIDER=mock`: checkout "pays" instantly, no account needed, and the UI says it is test mode.

To use real **Stripe Checkout in test mode** (free):
1. Create a free Stripe account and copy your **test** secret key (`sk_test_...`) from the dashboard (Developers → API keys, with Test mode on).
2. In `.env` set `PAYMENT_PROVIDER=stripe` and `STRIPE_SECRET_KEY=sk_test_...`, then `docker compose up --build -d`.
3. At checkout use card `4242 4242 4242 4242`, any future expiry, any CVC.

The backend refuses to start with a non-`sk_test_` key. Never commit `.env`.

## API

Public: menu and branches. Everything else requires `Authorization: Bearer <token>` (get one from login). Try it in Swagger UI.

| Endpoint | Description |
|---|---|
| `GET /api/categories` | All categories, in display order |
| `GET /api/menu-items?category=pizza&q=chicken&diet=veg` | Available items; all filters optional (`diet` = `veg` or `nonveg`) |
| `GET /api/menu-items/{id}` | One item, or `404` |
| `GET /api/search/mood?q=sugar rush&diet=veg&limit=8` | Smart search by mood/taste: dishes with a score and the taste tags that matched |
| `GET /api/branches` | The restaurant branches |
| `POST /api/auth/register` | Create a CUSTOMER account, returns a token |
| `POST /api/auth/login` | Returns a token |
| `GET /api/auth/me` | Current user (login required) |
| `POST /api/orders` | Create an order from item ids + quantities (server prices it) |
| `POST /api/orders/{id}/checkout` | Start payment, returns where to send the browser |
| `POST /api/orders/{id}/confirm-payment` | Verify payment with the provider and mark the order paid |
| `GET /api/orders`, `GET /api/orders/{id}` | Your own orders only |
| `GET /api/kitchen/overview`, `/api/counter/overview`, `/api/manager/overview` | Role-locked placeholders (kitchen, counter staff, manager; managers may enter all) |

## Smart (mood) search

Type a feeling instead of a dish name: *spicy*, *sugar rush*, *refreshing*, *comfort food*, or even *chatpata*. A small AI model that runs **inside the backend** (no keys, no internet, no cost) places every dish on a "map of meanings"; your words are placed on the same map and the nearest dishes win. Results show why they matched. Exact-word search is still available on the search page. How it works and its limits: `docs/decisions/0011-mood-search-embeddings-pgvector.md`.

The database image is built from `db/Dockerfile` (Postgres 16 + the pgvector extension), so the first `docker compose up --build` also compiles pgvector (about a minute). The first backend start embeds the 36 dishes in a few seconds.

## Running without Docker for the backend (faster dev loop)

```bash
docker compose up postgres        # only the database
cd backend && mvn spring-boot:run # backend on your machine (needs JDK 21+)
```

## Tests

```bash
cd backend && mvn test            # JUnit 5 + Mockito + Testcontainers (integration tests need Docker running; first run pulls the pgvector/pgvector:pg16 test image)
cd frontend && npm test           # Vitest: cart logic, tracking, Analytics, ProtectedRoute, safeNext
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

Full plain-English plan in [`docs/ROADMAP.md`](docs/ROADMAP.md).

- [x] **Phase 0**: skeleton, Docker Compose, hello endpoint
- [x] **Phase 1**: storefront MVP (menu, search, cart, seed data)
- [x] **Phase 2**: auth (JWT, roles), orders, Stripe test checkout
- [x] **Phase 2.5**: "Who are you?" gateway + role-based interfaces (customer, kitchen, staff, manager)
- [x] **Phase 2.6**: look and feel (veg/non-veg filter, dark mode, 3D-style cards, page transitions, dish photos)
- [x] **Phase 3**: smart "mood" search (embeddings + pgvector)
- [ ] Phase 4: live kitchen display + live order tracking
- [ ] Phase 5: staff clock in/out, shifts, employee profiles
- [ ] Phase 6: manager dashboard
- [ ] Phase 7 (stretch): simulated CCTV, multi-branch polish, deployment

## Screenshots

_To add: home page, item page, cart, checkout, order history. (Run the app and take them.)_
