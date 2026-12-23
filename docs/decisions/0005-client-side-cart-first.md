# 0005: Client-side cart first, server-side totals later

**Status:** accepted (revisit in Phase 2)

**Context:** Phase 1 has no accounts. A cart is just a list of "item + quantity" until checkout.

**Decision:** Keep the cart in React state, persisted to `localStorage`. Pure functions in `cart/cartLogic.ts` hold the rules (add, remove, cap quantity, total in integer cents).

**Why:** No login is needed to browse and fill a cart, the server stays stateless, and the logic is trivially unit-testable.

**Trade-offs:**
- The cart is per-device and not shared across browsers.
- The browser can lie about prices, so the displayed total is for display only. At checkout (Phase 2) the client sends only item ids and quantities, and the server recomputes the total from database prices.
- A server-side cart would sync across devices but needs identity, storage and cleanup of abandoned carts.
