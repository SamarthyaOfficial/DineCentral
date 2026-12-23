# 0006: Analytics-ready without coupling

**Status:** accepted

**Context:** DineCentral will later be the site analysed by a separate project (ClickStream Analytics).

**Decision:**
- One `<Analytics />` component at the root injects `${VITE_CLICKSTREAM_URL}/tracker.js` only if the variable is set.
- `lib/track.ts` wraps `window.clickstream?.track` as a safe no-op, with a typed map of the exact event names and their allowed props (non-identifying only).
- Stable `id`s and `data-track` attributes on key elements; semantic HTML and real links so automated visitors behave predictably.

**Why:** The shop works identically with or without analytics. Typed events make it a compile error to send a wrong or personal prop.

**Trade-offs:** Slight extra code in components (a `track()` call per key moment). Three events (`payment_submitted`, `order_placed`, `order_tracking_viewed`) are defined but only called once their features exist (Phases 2 and 3).
