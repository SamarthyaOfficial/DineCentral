# 0012: Live updates with Server-Sent Events (SSE), not WebSocket

**Status:** accepted and built (Phase 4)

**Context:** The kitchen screen, counter screen and a customer's order page must update the moment an order changes, without refreshing.

**The two options, simply:**
- **WebSocket:** one long-lived two-way channel; either side can send at any time. Best for chat, games, collaborative editing.
- **SSE:** a normal HTTP request the server keeps open and writes to. One direction only (server to browser), with automatic reconnection in browsers.

**Decision:** SSE. Every live feature here is "the server tells the screen something changed". Actions go the other way as ordinary POST requests (with normal validation, security and error codes). SSE is plain HTTP, so it passes through our existing security filter, proxies and logs with no new protocol.

**How it works here:**
- An in-memory hub (`OrderEventBroadcaster`) has topics (`branch:1`, `order:42`). Screens subscribe; order changes publish after the database transaction commits.
- Messages carry only "order 42 is now READY". The screen then re-fetches through the normal, access-checked API. No order details travel on the stream, and a missed message cannot leave a screen wrong (it also refetches when it reconnects).
- A heartbeat every 25 s keeps idle connections open; a capacity cap (2000) protects memory; connections end after 30 min and the browser reconnects.
- The browser's built-in `EventSource` cannot send an `Authorization` header, and our login token travels in that header. So the client uses `fetch()` and reads the response stream itself (small parser, backoff reconnect, gives up on 401/403/404).

**Trade-offs and limits:**
- The hub lives in one server's memory. With several backend instances, a change handled by instance A would not reach screens connected to instance B. Fix: a message bus (Redis pub/sub or Postgres LISTEN/NOTIFY) between instances.
- One-way only. If we later need chat (customer to kitchen), WebSocket becomes worth it.
- Browsers limit open connections per site on HTTP/1.1 (about 6); HTTP/2 removes that limit.
- Each open screen holds one server connection: fine for a restaurant, something to measure at large scale.
