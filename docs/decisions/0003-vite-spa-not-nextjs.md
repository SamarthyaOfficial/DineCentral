# 0003: React + Vite (SPA), not Next.js

**Status:** accepted

**Context:** We already have a full backend (Spring Boot). The app is mostly interactive (cart, dashboards, live screens).

**Decision:** A single-page app built with Vite, talking to the REST API.

**Why:** Next.js adds its own server layer (SSR, API routes) that duplicates what Spring does and adds concepts to learn. One language and mental model per layer is simpler.

**Trade-offs:** No server-side rendering, so weaker SEO and a slower first paint for public pages. Acceptable here; revisit if the public menu needs SEO.
