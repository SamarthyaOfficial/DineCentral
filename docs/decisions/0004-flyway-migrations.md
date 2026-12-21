# 0004: Flyway migrations own the schema

**Status:** accepted

**Context:** Hibernate can auto-create/alter tables (`ddl-auto=update`), which is convenient but unpredictable.

**Decision:** Flyway runs versioned SQL files at startup; Hibernate is set to `validate` (checks entities match tables, never changes them).

**Why:** The schema is reviewed in git, reproducible on any machine, and changes are explicit and ordered, which is the same process production would use.

**Trade-offs:** More typing (we write SQL by hand); a migration that has already run must never be edited, so we add a new one instead.
