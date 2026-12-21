# 0001: Layered monolith, not microservices

**Status:** accepted

**Context:** One developer, modest traffic, features (orders, menu, staff) that share data and need transactions.

**Decision:** One Spring Boot application with layers controller → service → repository, organized by feature package.

**Why:**
- Placing an order touches users, menu, orders and payments. In a monolith this is one DB transaction; across services it becomes a distributed workflow (sagas, retries, partial failure).
- One thing to build, run, debug and deploy.
- No team or scaling boundary that justifies the operational cost.

**Trade-offs:** The whole app scales and deploys as one unit; a bug can take everything down; a big codebase can get tangled without discipline.

**How it could be split later:** Feature packages already form seams (auth, menu, orders, kitchen, staff). Extract one behind an API or message queue when a clear need appears (e.g. the kitchen display's live-update load).
