# DineCentral

**Live demo:** https://dine-central-delta.vercel.app (free hosting: after a pause, loading data can take a minute or two while the server wakes).

**Android app:** the APK is the live site shown full screen (a Trusted Web Activity). Build it with `python scripts/build-apk.py` (needs the Android SDK and your own signing key); the source is in `android/`.

A restaurant operations platform for **customers** (menu, cart, checkout, live order tracking), **staff** (clock in/out, kitchen display) and **managers** (attendance, sales, branches).

> Status: **all planned phases built.** A multi-branch restaurant platform: customers browse a photo menu (with mood search), order and pay, and track the order live; kitchen and counter staff work from live screens and a time clock; managers see sales, staff, schedules and a simulated camera wall. Details in [`docs/ROADMAP.md`](docs/ROADMAP.md).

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
| `rider@dinecentral.local` | RIDER (Downtown branch) |

Each browser tab keeps its own login, so you can have a customer and the kitchen open side by side (a new tab starts from the last login). Pick the matching door on the start page: Customer, Restaurant team (kitchen, staff) or Manager. A wrong door is refused. You can also click **Sign up** at the customer door to create your own customer account.

## Food assistant: built-in rules, optional AI

The assistant works with no setup: safety rules written in code filter the menu for each condition. To let Claude word the answers (it still can only choose among dishes the rules approved):
1. Create an API key in the [Anthropic Console](https://console.anthropic.com) (usage is billed to that account).
2. In `.env` set `ANTHROPIC_API_KEY=...` (never commit it), optionally `ANTHROPIC_MODEL=` (default `claude-opus-5-5`; a smaller model costs less), then `docker compose up -d`.

The dish facts the rules use (sugar, salt, spice, allergens) are **estimates**, not tested nutrition data. See `docs/decisions/0017-food-assistant-rules-first-ai-second.md`.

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
| `GET /api/kitchen/orders`, `POST /api/kitchen/orders/{id}/status` | Kitchen queue and moving orders PAID, PREPARING, READY (kitchen + manager; own branch) |
| `GET /api/counter/orders`, `POST /api/counter/orders/{id}/complete` | Ready orders and hand-over (counter staff + manager) |
| `GET /api/kitchen/stream`, `/api/counter/stream`, `/api/orders/{id}/stream` | Live updates (Server-Sent Events) for a branch, or for the customer's own order |
| `GET /api/me/clock`, `POST /api/me/clock/in`, `/out`, `GET /api/me/shifts` | Time clock and own shifts (kitchen and counter staff) |
| `GET/POST /api/manager/employees`, `PATCH /api/manager/employees/{id}` | List, create and deactivate employee accounts (managers) |
| `GET/POST /api/manager/shifts`, `DELETE /api/manager/shifts/{id}`, `GET /api/manager/attendance` | Plan shifts and read the daily attendance report (managers) |
| `GET /api/manager/dashboard?days=7&branchId=` | Sales, top dishes, branch comparison, live counts (managers) |
| `WS /ws/chat` | Order chat (WebSocket). First message `{"type":"join","orderId":..,"token":..}`; customer, branch staff and managers only |
| `POST /api/orders/{id}/collected` | The customer confirms they picked up their own ready order (kitchen staff can also mark it from their board) |
| `GET /api/chat/orders/{id}/messages` | The same conversation over plain HTTP (same access rules) |
| `PATCH /api/auth/me`, `POST /api/auth/me/password` | Change your own name or password |
| `GET /api/config`, `POST /api/auth/google` | Public settings; sign in with Google (customers) |
| `GET /api/rider/orders`, `POST /api/rider/orders/{id}/accept`, `/picked-up`, `/delivered` | Rider deliveries (riders only) |
| `GET /api/manager/orders?branchId=&status=&page=` | Whole-restaurant order history (managers) |
| `GET /api/assistant/conditions`, `POST /api/assistant/chat` | Food assistant: conditions list, and ask for dishes that suit conditions (login required, 20 questions per 10 minutes) |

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

## What is in the app

- **Start page** ("Who are you?"): customer, restaurant team or manager door. The server decides the real role.
- **Customers:** photo menu, veg / non-veg filter, smart mood search, cart, account, checkout, order history with a live progress bar. Dark and light themes.
- **Customer extras:** a **Food assistant** (tick diabetes, low salt, allergies...; it suggests dishes that fit) and a **chat with the kitchen** on each paid order.
- **Kitchen:** live board (New, Preparing, Ready) with a chat per order and a "new message" badge, clock in/out, own shifts.
- **Counter staff:** live list of ready orders to hand over, clock in/out.
- **Managers:** dashboard, employee accounts, schedule and attendance, simulated cameras, plus the kitchen and counter screens for any branch.
- Photo credits are on the site at `/credits` and in `docs/PHOTO_CREDITS.md`.

## Project layout

```
DineCentral/
├── backend/          Spring Boot API (controller → service → repository)
│   └── src/main/resources/db/migration/   Flyway SQL migrations (schema + seed)
├── db/               Dockerfile: Postgres 16 + pgvector
├── frontend/         React + Vite + TypeScript + Tailwind
├── docs/
│   ├── STUDY_GUIDE.md       plain-English explanation of every idea (start here)
│   ├── ROADMAP.md, DEPLOYMENT.md, PHOTO_CREDITS.md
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
- [x] **Phase 4**: live kitchen display + live order tracking
- [x] **Phase 5**: staff clock in/out, shifts, employee profiles
- [x] **Phase 6**: manager dashboard
- [x] **Phase 7** (stretch): simulated CCTV wall, multi-branch throughout; deployment is documented, not performed (`docs/DEPLOYMENT.md`)

## Screenshots

_To add: home page, item page, cart, checkout, order history. (Run the app and take them.)_
