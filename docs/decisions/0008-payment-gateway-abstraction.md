# 0008: PaymentGateway interface, Stripe Checkout, verify-by-API instead of webhooks

**Status:** accepted

**Context:** We need Stripe (test mode) payments, but a fresh clone must work with no Stripe account, and tests must not call the network.

**Decision:**
- The app depends on a `PaymentGateway` interface. Two implementations: `StripePaymentGateway` (when `PAYMENT_PROVIDER=stripe`, `sk_test_` keys only) and `MockPaymentGateway` (default).
- Use **Stripe Checkout** (Stripe-hosted page), so card data never touches our servers.
- After the redirect back, the server asks the provider whether the session is paid (`isPaid`) and only then marks the order PAID. The browser's word is never trusted.

**Why not webhooks?** Production systems should add them (Stripe calls us, so orders are marked paid even if the user closes the tab). They need a public URL or the Stripe CLI, which breaks "clone and run". The verify-on-return design is correct and idempotent; webhooks would be an additional trigger calling the same confirm logic.

**Trade-offs:**
- If the user pays and never returns, the order stays PENDING_PAYMENT until a webhook or reconciliation job exists.
- The provider call happens inside a DB transaction (connection held for its duration). Fine here; at scale, split into two short transactions.
- Abandoned PENDING_PAYMENT orders accumulate; a scheduled cleanup would cancel them after N minutes.
- Orders are currency-fixed (USD).
