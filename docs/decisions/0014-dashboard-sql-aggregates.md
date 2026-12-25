# 0014: Dashboard numbers come from SQL aggregates

**Status:** accepted and built (Phase 6)

**Decision:** Sales, top dishes and branch comparison are computed by the database (`COUNT`, `SUM`, `GROUP BY`) in hand-written SQL (`JdbcClient`), not by loading orders into Java objects. Only paid orders (PAID, PREPARING, READY, COMPLETED) count as sales. The service fills days with no sales with zeros so charts have no gaps.

**Why:** a report is a question about many rows; the database answers it in one pass and sends back a handful of numbers. Loading every order through JPA would be slower and wasteful. Prices come from the snapshot on each order line, so history never changes when the menu does.

**Trade-offs / limits:**
- Aggregates run over the live tables. With millions of orders you would add indexes, a read replica or pre-computed daily summary tables.
- Days are UTC days (see decision 0013).
- The "in the kitchen now" number uses the same 24-hour window as the kitchen screen.
- Charts are plain HTML/CSS with an accessible table alternative, not a charting library: fewer dependencies, fewer features (no zoom or tooltips beyond the browser's).
- The CCTV wall is simulated animation, clearly labelled. Real cameras would need a video pipeline (RTSP/HLS), storage and privacy compliance, none of which is attempted.
