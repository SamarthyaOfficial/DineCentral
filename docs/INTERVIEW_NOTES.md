# DineCentral: Interview Notes

Living document, updated at the end of every phase. Written so *I* can explain the project, not just run it.

## 1. Architecture overview (as of Phase 0)

```
 Browser ──HTTP──▶ React (Vite dev server :5173)
                      │  /api/* proxied (dev) 
                      ▼
               Spring Boot :8080
        Controller → Service → Repository
                                   │ JPA/Hibernate (SQL)
                                   ▼
                            PostgreSQL :5432
                      (schema owned by Flyway migrations)
```

- **Layered monolith**: one deployable backend, strict layers. Controller = HTTP only; Service = business rules + transactions; Repository = persistence.
- **Entity vs DTO**: entities mirror tables (internal); DTOs are the public API shape (`Greeting` vs `HelloResponse`).
- **Flyway owns the schema**; Hibernate is set to `validate` only, so it checks but never changes tables.
- **Config via environment variables** (`application.yml` uses `${VAR:default}`), so the same build runs locally and in Docker.

## 2. Data model

Phase 0 has one throwaway table. Real model arrives in Phase 1.

```mermaid
erDiagram
    GREETINGS { bigint id PK
                varchar message }
```

## 3. Request-flow walkthroughs

**GET /api/hello**
1. Browser (React `useEffect`) calls `fetch('/api/hello')`.
2. Vite dev proxy forwards it to `localhost:8080` (one origin for the browser, so no CORS issue in dev).
3. `HelloController` maps the URL and calls `HelloService.hello()`.
4. Service asks `GreetingRepository` for the first row; Spring Data runs `SELECT ... ORDER BY id LIMIT 1`.
5. Service maps the entity to a `HelloResponse` DTO and stamps the time using an injected `Clock`.
6. Jackson serializes the DTO to JSON; React renders it.

## 4. Key decisions and trade-offs

See `docs/decisions/`. Summary:
- Monolith over microservices (0001)
- PostgreSQL over NoSQL (0002)
- Vite SPA over Next.js (0003)
- Flyway migrations over Hibernate auto-DDL (0004)

## 5. What I'd do differently / how this scales

- Run several backend instances behind a load balancer (stateless API makes this easy; DB is the bottleneck first).
- Add read replicas / caching for the menu (read-heavy, rarely changes).
- Split along natural seams (orders, auth, kitchen) only when a team or load boundary demands it.

## 6. Testing notes

- **Unit test** (`HelloServiceTest`): one class, mocks for collaborators, no Spring, no DB. Fast. Used for business rules.
- **Integration test** (from Phase 1/2): real Spring context + real Postgres (Testcontainers), checks the layers work *together*.
- A frozen `Clock` makes time-dependent logic deterministic.

## 7. Glossary

| Term | Meaning |
|---|---|
| REST | Convention: URLs are nouns, HTTP methods are verbs, stateless requests |
| DTO | Object shaped for the API, not the database |
| Entity | Java class mapped to a DB table |
| JPA / Hibernate | Spec / implementation for mapping objects to relational tables |
| Dependency injection | Framework builds objects and passes dependencies in via constructors |
| Bean | An object managed by Spring's container |
| Migration | Versioned SQL script that evolves the schema (Flyway) |
| Transaction | A group of DB changes that all succeed or all roll back |
| CORS | Browser rule blocking cross-origin requests unless the server allows them |
| Docker Compose | Tool that starts several containers from one YAML file |
