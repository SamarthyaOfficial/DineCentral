# DineCentral: Interview Notes

Living document, updated at the end of every phase. Written so *I* can explain the project, not just run it.

## 1. Architecture overview (as of Phase 1)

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

**Add to cart.** Entirely client-side: `AddToCartButton` → `cart.add` → pure `addLine` → state update → `useEffect` persists to `localStorage`. No server call yet.

## 4. Key decisions and trade-offs

See `docs/decisions/`:
- 0001 Monolith over microservices
- 0002 PostgreSQL over NoSQL
- 0003 Vite SPA over Next.js
- 0004 Flyway migrations over Hibernate auto-DDL
- 0005 Client-side cart in Phase 1, server-side totals in Phase 2
- 0006 Analytics-ready without coupling

Smaller choices worth remembering:
- **`BigDecimal` / `NUMERIC(10,2)` for money** (never `double`); frontend sums in integer cents.
- **LAZY `@ManyToOne` + `JOIN FETCH` query** to avoid the N+1 problem.
- **`open-in-view: false`** so lazy loading can't silently happen in the web layer.
- **Seed via migration** so every fresh clone has the same data with no manual step.
- **Search = `LIKE '%q%'` on lower-cased name/description.** Fine for 36 rows; a real catalogue would use Postgres full-text search or a trigram index.

## 5. What I'd do differently / how this scales

- Menu is read-heavy and rarely changes: cache it (HTTP caching headers, or Redis) and add pagination once it grows.
- Replace `LIKE` search with Postgres full-text search (`tsvector`) or a dedicated search engine.
- Per-branch menus and stock need a join table (`branch_menu_items`) when branches differ.
- Escape `%`/`_` in user search text (currently treated as wildcards, harmless but imprecise).

## 6. Testing notes

- **Unit** (`MenuServiceTest`, `HelloServiceTest`, `cartLogic.test.ts`, `track.test.ts`): one unit in isolation, no DB, milliseconds.
- **Integration** (`MenuApiIntegrationTest`): whole Spring app against a real Postgres in a throwaway Testcontainers container; runs our real migrations. Catches wrong SQL, mapping and migration errors. Needs Docker.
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
| Docker Compose | Tool that starts several containers from one YAML file |
