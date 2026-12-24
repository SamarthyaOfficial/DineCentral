# DineCentral Roadmap (updated 2026-12-24)

Plain-English plan. Each phase is small on purpose: a few related things, then a stop for review. Every phase also adds a short, jargon-light section to `STUDY_GUIDE.md` (no quizzes).

## Done

- **Phase 0:** skeleton (website + backend + database talking to each other)
- **Phase 1:** menu, categories, search, item pages, cart
- **Phase 2:** sign up / log in, orders priced by the server, payment (mock; Stripe test mode ready), order history

## Next (recommended order)

### Phase 2.5: Look and feel (the easy, visible wins)
Small, mostly frontend. Good for motivation and nothing here is conceptually hard.
- **Veg / non-veg switch** on the menu: All, Veg only, Non-veg only. (We already store a "vegetarian" flag on every dish, so this is mostly a button plus a filter.) Your choice is remembered.
- **Dark and light mode** switch. Starts with whatever your computer uses; your choice is remembered.
- **More immersive cards:** soft layered shadows, a light edge highlight and a gentle "lift" when you hover, so boxes look raised like physical cards. (This is styling trickery, not real 3D graphics, which keeps it fast and accessible.)
- **Page transitions:** pages fade or slide in as you move around. Uses a small animation library (Motion). It will respect the "reduce motion" setting for people who get dizzy from animations.
- **Dish photos:** a small photo on each card, and when you click a dish, a bigger photo with the full description. See "Open decision: photos" below.

### Phase 3: Smart "mood" search
Type "something spicy and tangy", "chatpata" or "sugar rush", and get dishes that *match the feeling*, not just the exact words. This is the most interesting technical piece, so it gets its own phase and a proper explanation first.

**How it works, in plain English:** a small AI model turns any piece of text into a list of numbers that acts like a **location on a map of meanings**. Words that mean similar things land close together ("spicy" is near "fiery" and "hot"; "dessert" is near "sweet"). We turn every dish's description into a point on that map once and store it. When you type a mood, we turn *that* into a point too, and ask the database "which dishes are closest?". That database feature is a **vector database**; we use the **pgvector** add-on for PostgreSQL, so we do not need a new service. Ordinary word search stays as a backup.

**Choices and why:**
- The model runs **inside our own backend** (a small free model, a ~100 MB one-time download). No paid API, no keys, no data sent anywhere.
- Honest limitation: small models understand "spicy" and "sugar rush" well, but a Hindi slang word like "chatpata" written in English letters may confuse them. Fix: give each dish a few **taste tags** (spicy, tangy, sweet, creamy, comfort, light...) and add a tiny synonym list (chatpata becomes spicy + tangy). "Embeddings plus a safety net" is also a better interview story than "embeddings solve everything".
- Needs: the database image is swapped for one that includes pgvector (same Postgres, plus the extension); a taste-tags column on dishes.

### Phase 4: Roles and the kitchen (live)
- **Four roles:** CUSTOMER, KITCHEN (cooks), STAFF (front-of-house workers), MANAGER.
  - **KITCHEN:** can see and use the kitchen display screen only (plus clock in/out later).
  - **STAFF:** counter work, such as handing over ready orders, plus clock in/out later.
  - **MANAGER:** everything, plus the dashboard later.
  - **CUSTOMER:** the storefront and their own orders.
- **Kitchen display screen:** new paid orders pop up live; cooks tap "Preparing" and "Ready".
- **Live order tracking** for customers: the order page updates by itself when the kitchen changes the status.
- **How it updates live:** we'll compare two techniques (SSE and WebSocket) in plain terms first. My recommendation is SSE, the simpler one-way "server tells the page" channel.
- Role checks happen on the server (the doorman), not just by hiding buttons.

### Phase 5: Staff time and employee profiles
Clock in / clock out, shifts, employee profiles.

### Phase 6: Manager dashboard
Attendance, employees, sales, and branch views (two branches already exist).

### Phase 7 (stretch): Simulated CCTV, multi-branch polish, going online (deployment)

## Why this order
- **Customer side first, then the restaurant's back office.** The storefront (looks, photos, smart search) is finished before the staff features. That is also the better moment to connect your ClickStream Analytics project: its data about searches and clicks will be much more interesting once mood search exists.
- **Easy wins before the hard concepts.** Phase 2.5 gives quick visible progress; Phase 3 and Phase 4 are the two heavy ideas, and each gets its own lesson first.
- You can swap Phase 3 and Phase 4 if you would rather have the kitchen screen first. Nothing depends on the other.

## Everything stays free
Free pieces only: pgvector (free), the small embedding model (free, runs locally), Motion (free), free-licence photos. Nothing here needs a paid service. The only optional outside account is a free Stripe test key.

## Decisions made
- **Photos:** placeholder art first. Thumbnails and the big dish view get built now; real photos are swapped in later by replacing files (stored in the project, resized, not hot-linked).
- **Roles:** four roles. CUSTOMER, KITCHEN (cooks, kitchen screen only), STAFF (counter / front-of-house), MANAGER.
