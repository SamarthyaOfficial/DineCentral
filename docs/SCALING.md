# Scaling the live features (SSE and WebSocket) and where Redis fits

Today DineCentral runs **one backend server**. The live features (kitchen board, order tracking, order chat) keep their open connections in that server's memory. That is correct and simple for one restaurant chain on one machine.

## The problem with two servers
Imagine two backend copies, A and B, behind a load balancer. The customer's phone is connected to A; the kitchen tablet is connected to B. The customer sends a chat message to A. A saves it and tells everyone *it* knows about, but the kitchen tablet is connected to B, so it hears nothing. The same happens to "order is ready".

## What a shared message system does
Redis (used here as **pub/sub**, "publish/subscribe") is a small, very fast message board that both servers talk to:
1. Server A saves the message, then *publishes* "order 42: new message" to a Redis channel.
2. Every server (A and B) is *subscribed* to that channel, so both hear it.
3. Each server forwards it to the browsers connected to *itself*.

The database stays the single source of truth; Redis only carries the "something happened" nudge. If a nudge is lost, screens refetch on reconnect anyway (that is already how the SSE design works).

## Do we need it?
**Not today.** Add it only when you actually run more than one backend instance: for a load balancer, for zero-downtime deploys, or past roughly a few thousand simultaneous connections. A single Spring Boot server comfortably handles thousands of open connections.

## Cheaper alternatives before Redis
- **Postgres LISTEN/NOTIFY:** the database we already run can broadcast small messages to all servers. No new service. Good up to modest volumes.
- **Sticky sessions:** make the load balancer send the same person to the same server. Does not fix kitchen-vs-customer (they are different people on different servers), so it is not enough here.

## How we would add Redis (the plan)
1. Add `docker run redis` (one more container) and the Spring Data Redis dependency.
2. Put a small interface in front of the in-memory hubs (`OrderEventBroadcaster`, `ChatWebSocketHandler`): `publish(topic, message)`.
3. Implementation 1 (today): deliver straight to local connections. Implementation 2: publish to Redis; a listener on every server delivers to its local connections.
4. Keep "publish only after the database commit". Test with two real backend instances and one Redis in Testcontainers.
This is a day of work, and nothing in the current code has to be thrown away.
