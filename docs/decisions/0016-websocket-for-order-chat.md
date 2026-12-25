# 0016: WebSocket for the customer-to-kitchen order chat

**Status:** accepted and built

**Context:** After paying, a customer wants to say "please make it less spicy", and the kitchen wants to answer. This is the first feature where the browser sends messages as often as it receives them. [Decision 0012](0012-sse-not-websocket.md) chose SSE for everything one-way and said chat would be the moment a WebSocket pays off.

**Decision:** one WebSocket endpoint, `/ws/chat`, handled by `ChatWebSocketHandler`. Everything else stays on SSE.

**How it works:**
- The browser opens the socket, then sends a first `join` message with the order id and its login token. Browsers cannot put an `Authorization` header on a WebSocket, and a token in the URL would end up in server logs, so the token travels inside the first message. Until a valid `join` arrives the connection can do nothing, and it is closed after 10 seconds.
- Every rule lives in `ChatService`, never in the browser: the customer who owns the order, kitchen and counter staff of the order's branch, and managers may join. Anyone else gets "not available", exactly like a missing order. The chat opens when the order is paid, accepts messages while it is PAID, PREPARING or READY, and becomes read-only after hand-over.
- Limits: 300 characters per message, 100 messages per order, 8 messages per 10 seconds per connection, 4 KB per frame (checked in the handler), 1000 connections, and a 5-minute idle timeout (the browser sends a ping every 25 s).
- Messages are saved in `order_messages` first. They are broadcast only after the database commit, to everyone in that order's chat (the sender included, so everyone sees the same saved message with its real id). The kitchen board also hears a small `chat-message` event over the existing SSE stream, which lights a "new message" badge on the order card.
- The browser reconnects with growing pauses. After a drop it joins again and receives the full conversation, so nothing is lost. If the server refuses the join (no access, expired login) it stops retrying.

**Trade-offs and limits (honest list):**
- Connections live in this server's memory, so it is **one backend instance only**, like SSE. Several instances would need a shared message bus (see `docs/SCALING.md`).
- A WebSocket stays open after its login token expires (up to 1 hour of validity). A deactivated employee is checked when joining or sending, but an already-open session of a customer is not cut. Acceptable for a 300-character chat about an order that lasts minutes; a real product would close sockets when the token expires.
- Plain text only: messages are shown as text (React escapes them), no HTML, no files, no images.
- No read receipts and no typing indicator. No moderation beyond length and rate limits.
- Origin check: only our own website (`FRONTEND_URL` and localhost:5173) may open the socket.
