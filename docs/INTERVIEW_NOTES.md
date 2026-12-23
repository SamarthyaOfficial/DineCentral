# DineCentral: Interview Notes

Living document, updated at the end of every phase. Written so *I* can explain the project, not just run it.

## 1. Architecture overview (as of Phase 2)

```
 Browser ──HTTP──▶ React SPA (Vite dev server :5173)
   │  cart + recently viewed live in localStorage
   │  /api/* proxied (dev)
   ▼
 Spring Boot :8080 (8081 locally)
   Controller → Service → Repository
                              │ JPA/Hibernate (SQL)
                              ▼
                       PostgreSQL :5432
                (schema + seed owned by Flyway migrations)
```

- **Layered monolith**: one deployable backend, strict layers. Controller = HTTP only; Service = business rules + transactions; Repository = persistence.
- **Entity vs DTO**: entities mirror tables (internal); DTOs are the public API shape (`MenuItem` vs `MenuItemDto`). DTO mapping happens inside the service transaction.
- **Flyway owns schema and seed data**; Hibernate is set to `validate` only.
- **Config via environment variables** (`${VAR:default}` in `application.yml`); one root `.env` feeds Docker Compose, the backend and the Vite dev server.
- **Frontend**: React Router with real URLs, a typed API client (`lib/api.ts`), pure cart logic separated from React (`cart/cartLogic.ts`), cart state shared through Context and persisted to `localStorage`.
- **Security**: BCrypt-hashed passwords; stateless JWT verified by a filter; deny-by-default authorization; user id always taken from the verified token, never from the request.
- **Orders**: the client sends item ids + quantities only; the server prices everything from the database, snapshots name/price into order lines, and saves order + lines in one transaction.
- **Payments**: `PaymentGateway` interface with `StripePaymentGateway` (test keys only) and `MockPaymentGateway` (default).
- **Analytics-ready, not coupled**: `<Analytics />` injects a script only if `VITE_CLICKSTREAM_URL` is set; `lib/track.ts` is a typed no-op when no tracker exists.

## 2. Data model

```mermaid
erDiagram
    CATEGORIES ||--o{ MENU_ITEMS : "has many"
    CATEGORIES { bigint id PK
                 varchar slug UK
                 varchar name
                 varchar emoji
                 int sort_order }
    MENU_ITEMS { bigint id PK
                 bigint category_id FK
                 varchar name
                 varchar description
                 numeric price
                 boolean vegetarian
                 boolean available }
    BRANCHES   { bigint id PK
                 varchar name
                 varchar address
                 varchar phone }
```

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    BRANCHES ||--o{ ORDERS : "picked up at"
    ORDERS ||--|{ ORDER_ITEMS : contains
    MENU_ITEMS ||--o{ ORDER_ITEMS : "referenced by id"
    USERS { bigint id PK
            varchar email UK
            varchar password_hash
            varchar full_name
            varchar role }
    ORDERS { bigint id PK
             bigint user_id FK
             bigint branch_id FK
             varchar status
             numeric total
             varchar payment_reference UK
             bigint version
             timestamptz created_at
             timestamptz paid_at }
    ORDER_ITEMS { bigint id PK
                  bigint order_id FK
                  bigint menu_item_id FK
                  varchar item_name
                  numeric unit_price
                  int quantity }
```

`order_items.item_name` and `unit_price` are **snapshots**: changing a menu price later must not rewrite history.
`branches` is not linked to menu items yet. Per-branch availability and orders per branch come in later phases.
(`greetings` from Phase 0 still exists as a throwaway table.)

## 3. Request-flow walkthroughs

**Browse a category (`/category/pizza`)**
1. React Router matches `/category/:slug` and renders `MenuPage`.
2. `useApi` calls `GET /api/menu-items?category=pizza` (Vite proxy forwards to Spring in dev).
3. `MenuController` binds `category` via `@RequestParam` and calls `MenuService.searchItems`.
4. The service normalizes null/blank filters to `""` and calls `MenuItemRepository.search`.
5. One JPQL query with `JOIN FETCH` loads items and their categories in a single SQL statement.
6. The service maps entities to `MenuItemDto`; Jackson serializes them; React renders `ItemCard`s.
7. `view_category` is sent to the (optional) tracker.

**Log in and place a paid order (the most important flow)**
1. `POST /api/auth/login` -> `AuthService` loads the user by email and checks `BCrypt.matches`. Wrong email and wrong password give the *same* 401 message (no user enumeration). A JWT with `sub`=id and `role` is returned.
2. React stores `{token, user}` in `localStorage`; `api.ts` adds `Authorization: Bearer ...` to every later call.
3. On every request `JwtAuthFilter` verifies the signature and expiry and puts `AuthUser(id, role)` in the SecurityContext. No DB lookup.
4. Checkout page: `POST /api/orders` with `{branchId, items:[{menuItemId, quantity}]}`. `OrderService.create` loads real items and prices, rejects unavailable items and quantities over 20, builds `Order` + snapshotted lines, saves all in ONE transaction. Status `PENDING_PAYMENT`.
5. `POST /api/orders/{id}/checkout` -> gateway creates a payment session; we store its reference on the order; browser is redirected to the payment page (Stripe-hosted, or straight back in mock mode).
6. Browser returns to `/checkout/success?order=..&session_id=..` -> `POST /api/orders/{id}/confirm-payment`. The server checks the reference belongs to THIS order, asks the provider `isPaid`, then `order.markPaid()`. Repeating the call is harmless (idempotent). `@Version` stops two simultaneous confirms from both winning.
7. `GET /api/orders` returns only the caller's orders (query filtered by `user.id`). Someone else's order id returns 404, not 403, so ids can't be probed.

**Add to cart.** Entirely client-side: `AddToCartButton` → `cart.add` → pure `addLine` → state update → `useEffect` persists to `localStorage`. No server call yet.

## 4. Key decisions and trade-offs

See `docs/decisions/`:
- 0001 Monolith over microservices
- 0002 PostgreSQL over NoSQL
- 0003 Vite SPA over Next.js
- 0004 Flyway migrations over Hibernate auto-DDL
- 0005 Client-side cart in Phase 1, server-side totals in Phase 2
- 0006 Analytics-ready without coupling

- 0007 Stateless JWT auth in localStorage (and its trade-offs)
- 0008 PaymentGateway abstraction, Stripe Checkout, verify-by-API instead of webhooks

Smaller choices worth remembering:
- **Mass assignment prevented**: `RegisterRequest` has no role field; the server sets CUSTOMER. Order requests have no price field.
- **Order status as a state machine** (`OrderStatus.allowedNext`), enforced inside `Order.moveTo`, tested exhaustively.
- **Optimistic locking** (`@Version`) on orders instead of DB row locks.
- **Open-redirect protection** in the frontend login (`safeNext`).
- **Fail fast config**: short JWT secret or a non-`sk_test_` Stripe key stops startup.
- **`BigDecimal` / `NUMERIC(10,2)` for money** (never `double`); frontend sums in integer cents.
- **LAZY `@ManyToOne` + `JOIN FETCH` query** to avoid the N+1 problem.
- **`open-in-view: false`** so lazy loading can't silently happen in the web layer.
- **Seed via migration** so every fresh clone has the same data with no manual step.
- **Search = `LIKE '%q%'` on lower-cased name/description.** Fine for 36 rows; a real catalogue would use Postgres full-text search or a trigram index.

## 4b. A bug I found by running it (good interview story)

**Symptom:** after paying, the success page showed "The order was changed by another request."
**Cause:** React StrictMode (dev) runs effects twice, so two `confirm-payment` requests raced. Both read the order as unpaid; the optimistic lock (`@Version`) correctly rejected the second write with a conflict, and the UI displayed that error although the first request had succeeded.
**Lesson:** the lock did its job (no double payment), but the API contract was wrong: confirming should be **idempotent**, a duplicate must return the paid order, not an error. Real clients retry and double-click too, so this is not just a dev artifact.
**Fix:** `confirmPayment` opens its transaction with `TransactionTemplate` so it can catch the conflict (it is thrown at *commit*, after a method-level `@Transactional` has already exited). On a conflict it re-reads the order and returns it if it is now paid; otherwise it still reports 409.
**Proof:** an integration test fires 6 simultaneous confirms and asserts all return 200. I verified it fails (409) with the fix disabled.
**Takeaway:** unit tests passed; only running the real flow in a browser exposed the race. Concurrency bugs need a concurrency test.

## 5. What I'd do differently / how this scales

- Menu is read-heavy and rarely changes: cache it (HTTP caching headers, or Redis) and add pagination once it grows.
- Replace `LIKE` search with Postgres full-text search (`tsvector`) or a dedicated search engine.
- Per-branch menus and stock need a join table (`branch_menu_items`) when branches differ.
- Payments: add Stripe **webhooks** (+ idempotency keys) so a paid order is confirmed even if the user closes the tab; add a scheduled job to cancel stale PENDING_PAYMENT orders.
- Auth: refresh tokens + revocation, login rate limiting, email verification, password reset; consider httpOnly cookies + CSRF protection.
- Move the provider call out of the DB transaction (two short transactions) under load.
- Escape `%`/`_` in user search text (currently treated as wildcards, harmless but imprecise).

## 6. Testing notes

- **Unit** (`MenuServiceTest`, `HelloServiceTest`, `cartLogic.test.ts`, `track.test.ts`): one unit in isolation, no DB, milliseconds.
- **Integration** (`MenuApiIntegrationTest`): whole Spring app against a real Postgres in a throwaway Testcontainers container; runs our real migrations. Catches wrong SQL, mapping and migration errors. Needs Docker.
- **Security-focused tests**: JWT forgery/tamper/expiry (frozen Clock), "client cannot choose role", "client price ignored", "user B cannot read user A's order", 401 vs 403 behaviour, generic login error.
- **State-machine tests**: every status transition, parameterized.
- **Frontend**: `ProtectedRoute` redirect, `safeNext` (open-redirect), error-message mapping.
- **Component** (`Analytics.test.tsx`): renders a React component in jsdom and asserts on the DOM.
- Why a real DB instead of H2 in tests: H2 behaves differently from Postgres, so tests can pass while production fails.

## 7. Glossary

| Term | Meaning |
|---|---|
| REST | Convention: URLs are nouns, HTTP methods are verbs, stateless requests |
| DTO | Object shaped for the API, not the database |
| Entity | Java class mapped to a DB table |
| JPA / Hibernate | Spec / implementation for mapping objects to relational tables |
| JPQL | SQL-like query language over entities instead of tables |
| N+1 problem | 1 query for a list + N extra queries for each item's relation; fixed with JOIN FETCH |
| Lazy loading | Related data is fetched only when first accessed |
| Foreign key | Column that points to another table's primary key |
| Index | Data structure that makes lookups on a column fast |
| Dependency injection | Framework builds objects and passes dependencies in via constructors |
| Bean | An object managed by Spring's container |
| Migration | Versioned SQL script that evolves the schema (Flyway) |
| Transaction | A group of DB changes that all succeed or all roll back |
| CORS | Browser rule blocking cross-origin requests unless the server allows them |
| SPA | Single-page app: one HTML page, JavaScript swaps the content |
| React Context | Way to share state with a whole component subtree without prop drilling |
| Custom hook | A function starting with `use` that packages reusable stateful logic |
| Generic (`<T>`) | A placeholder type filled in by the caller |
| Union type (`A \| B`) | A value that is either A or B |
| Testcontainers | Library that starts disposable Docker containers for tests |
| Authentication / Authorization | Proving who you are / deciding what you may do |
| Hashing + salt | One-way, slow transformation of a password; the random salt makes equal passwords hash differently |
| BCrypt | A deliberately slow password-hashing algorithm |
| JWT | Signed token: header.payload.signature; verifiable without a database lookup |
| Stateless | The server stores no per-user session between requests |
| Filter chain | Ordered filters every request passes before reaching a controller |
| 401 vs 403 | Not authenticated vs authenticated but forbidden |
| CSRF | Attack that abuses a browser's automatic cookie sending; not applicable to header-based tokens |
| XSS | Injected script running in your page; can read localStorage |
| Mass assignment | Bug where a client sets fields it shouldn't (e.g. its own role) |
| Idempotent | Doing it twice has the same effect as once |
| Optimistic locking | Detect conflicting updates with a version column instead of locking rows |
| Snapshot | Copy of data at a point in time (order line price) |
| Webhook | The provider calls YOUR server when something happens |
| Open redirect | Redirecting to an attacker-controlled URL taken from user input |
| Docker Compose | Tool that starts several containers from one YAML file |
