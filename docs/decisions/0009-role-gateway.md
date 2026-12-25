# 0009: "Who are you?" gateway with server-decided roles

**Status:** proposed (to be built in Phase 2.5)

**Context:** One platform serves customers, kitchen staff, counter staff and managers of a multi-branch restaurant chain. The owner wants the first screen to ask who the visitor is and show a role-specific interface.

**Decision:**
- First screen offers Customer / Restaurant team / Manager "doors". A door only chooses *which sign-in page and look* to show.
- The **server** decides the real role from the authenticated account. After login the user is routed by their real role; a mismatched door is refused politely.
- Only the Customer door allows self-registration. Employee accounts are created for people (seeded now, by a manager later).
- Each role gets its own app shell and its own protected backend area (`/api/kitchen/**`, `/api/manager/**`, ...), enforced by Spring Security with tests that the wrong role gets 403.
- Employee accounts belong to a branch; managers can see all branches.
- Customers can browse the menu without logging in.

**Why:** The choice screen is good UX and a strong demo, but a client-side choice is not security. Hiding links is cosmetic; the server enforces access. Keeping customer browsing open avoids forcing a login before looking at a menu.

**Trade-offs:** One extra click before the storefront (moves the home page to `/store`); employees must be provisioned by someone (no self-service signup); role changes need a new login because the role lives in the token (see decision 0007).
