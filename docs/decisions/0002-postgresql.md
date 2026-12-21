# 0002: PostgreSQL

**Status:** accepted

**Context:** Orders, payments and staff hours are relational data with strong integrity needs.

**Decision:** PostgreSQL via Spring Data JPA.

**Why:** ACID transactions, foreign keys and constraints protect money-related data; mature, free, widely used; rich SQL for dashboard aggregates (sales, attendance).

**Alternatives:** MongoDB (flexible documents, but weaker multi-document integrity and awkward for reporting joins); MySQL (fine, but Postgres has better features and tooling for this).

**Trade-offs:** Schema changes need migrations; horizontal write scaling is harder than with some NoSQL stores (not a concern at this scale).
