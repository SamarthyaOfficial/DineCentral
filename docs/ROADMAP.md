# DineCentral Roadmap (updated 2026-12-24)

Plain-English plan. Each phase is small on purpose: a few related things, then a stop for review. Every phase also adds a short, jargon-light section to `STUDY_GUIDE.md` (no quizzes).

## Done

- **Phase 0:** skeleton (website + backend + database talking to each other)
- **Phase 1:** menu, categories, search, item pages, cart
- **Phase 2:** sign up / log in, orders priced by the server, payment (mock; Stripe test mode ready), order history

- **Phase 2.5:** "Who are you?" gateway, four roles, role-based interfaces (built 2026-12-25)
- **Phase 2.6:** veg/non-veg filter, dark mode, 3D-style cards, page transitions, dish photos with placeholder art (built 2026-12-25)

## Next (recommended order)

### Phase 2.5 (DONE): "Who are you?" gateway and role-based interfaces
The first screen when the site opens: three big choices, **Customer**, **Restaurant team** (kitchen and counter staff) and **Manager**. Each leads to its own sign-in and its own interface.

**How it behaves:**
- **Customer:** goes straight into the storefront (no login needed to browse). You log in or sign up only when you order. This is the only door where you can create your own account.
- **Restaurant team / Manager:** go to a sign-in page for that door. There is no "sign up" here; these accounts are created for people (demo accounts now; the manager adds employees in Phase 5/6).
- **The server decides who you really are.** The sign-in checks your account's real role. After login you land on the interface for your *real* role. If a customer account tries the manager door, it is refused with a polite message. The door is only a convenience.
- **Each role gets its own app "shell":** its own navigation and layout. Customer = the storefront. Kitchen = kitchen screen (placeholder now, real in Phase 4). Staff = counter screen (placeholder now). Manager = dashboard (placeholder now). Real features fill these shells in later phases.
- **Locked on the server too:** kitchen and manager areas have their own protected backend addresses, and tests prove the wrong role gets a 403 (not allowed).
- **Adds the KITCHEN role** (and a demo kitchen account), so we have all four roles from the start.
- **Branches for a chain:** every employee account belongs to a branch (a manager can see all branches). This is what makes it a *chain* platform and not a single-restaurant app.

**Two things to keep in mind:**
- The gateway becomes the first page, so the storefront home moves to its own address (`/store`). All other storefront pages keep their addresses. For your future ClickStream visitor scripts, choosing "Customer" becomes one extra clickable step (a real link with a stable label), which is itself useful funnel data.
- "Platform for restaurant chains" is accurate: one company, many branches, several roles. It is not a multi-company (SaaS) product, so in an interview call it a "multi-branch restaurant chain platform" and don't claim more.

### Phase 2.6 (DONE): Look and feel (the easy, visible wins)
Small, mostly frontend. Good for motivation and nothing here is conceptually hard.
- **Veg / non-veg switch** on the menu: All, Veg only, Non-veg only. (We already store a "vegetarian" flag on every dish, so this is mostly a button plus a filter.) Your choice is remembered.
- **Dark and light mode** switch. Starts with whatever your computer uses; your choice is remembered.
- **More immersive cards:** soft layered shadows, a light edge highlight and a gentle "lift" when you hover, so boxes look raised like physical cards. (This is styling trickery, not real 3D graphics, which keeps it fast and accessible.)
- **Page transitions:** pages fade or slide in as you move around. Uses a small animation library (Motion). It will respect the "reduce motion" setting for people who get dizzy from animations.
- **Dish photos:** a small photo on each card, and when you click a dish, a bigger photo with the full description. See "Open decision: photos" below.

### Phase 3 (DONE): Smart "mood" search
Type "something spicy and tangy", "chatpata" or "sugar rush", and get dishes that *match the feeling*, not just the exact words. This is the most interesting technical piece, so it gets its own phase and a proper explanation first.

**How it works, in plain English:** a small AI model turns any piece of text into a list of numbers that acts like a **location on a map of meanings**. Words that mean similar things land close together ("spicy" is near "fiery" and "hot"; "dessert" is near "sweet"). We turn every dish's description into a point on that map once and store it. When you type a mood, we turn *that* into a point too, and ask the database "which dishes are closest?". That database feature is a **vector database**; we use the **pgvector** add-on for PostgreSQL, so we do not need a new service. Ordinary word search stays as a backup.

**Choices and why:**
- The model runs **inside our own backend** (a small free model, a ~100 MB one-time download). No paid API, no keys, no data sent anywhere.
- Honest limitation: small models understand "spicy" and "sugar rush" well, but a Hindi slang word like "chatpata" written in English letters may confuse them. Fix: give each dish a few **taste tags** (spicy, tangy, sweet, creamy, comfort, light...) and add a tiny synonym list (chatpata becomes spicy + tangy). "Embeddings plus a safety net" is also a better interview story than "embeddings solve everything".
- Needs: the database image is swapped for one that includes pgvector (same Postgres, plus the extension); a taste-tags column on dishes.

### Phase 4 (DONE): The live kitchen
(The four roles and their separate interfaces already exist from Phase 2.5; here the kitchen and counter screens become real.)
- **KITCHEN:** sees only the kitchen display screen (plus clock in/out later).
- **STAFF:** counter work, such as handing over ready orders, plus clock in/out later.
- **MANAGER:** everything, plus the dashboard later.
- **Branch-aware:** a kitchen screen only shows orders for its own branch.
- **Kitchen display screen:** new paid orders pop up live; cooks tap "Preparing" and "Ready".
- **Live order tracking** for customers: the order page updates by itself when the kitchen changes the status.
- **How it updates live:** we'll compare two techniques (SSE and WebSocket) in plain terms first. My recommendation is SSE, the simpler one-way "server tells the page" channel.
- Role checks happen on the server (the doorman), not just by hiding buttons.

### Phase 5 (DONE): Staff time and employee profiles
Clock in / clock out, shifts, employee profiles.

### Phase 6 (DONE): Manager dashboard
Attendance, employees, sales, and branch views (two branches already exist).

### Phase 7 (DONE in part): Simulated CCTV, multi-branch polish, going online
Simulated camera wall is built (clearly labelled, animation only). Multi-branch is built throughout (branch-scoped kitchen, staff, dashboard). Deployment is written up as a guide (`docs/DEPLOYMENT.md`); nothing is actually deployed.

## Later (ideas agreed but not built yet)
- **"Call the waiter" over WebSocket:** a customer taps one button on their table/order page; staff screens get an instant alert and one tap acknowledges it, and the customer sees "someone is on their way". (Reuses the chat WebSocket plumbing.)
- **Shared table cart:** friends at one table add dishes to one live cart together.
- **Redis (or Postgres LISTEN/NOTIFY) between backend servers:** only needed when running more than one backend instance. See `docs/SCALING.md`.

## Why this order
- **Roles first (2.5).** The gateway and the role-based shells are the backbone of the "full platform" pitch, and every later feature (kitchen, staff time, dashboard) simply plugs into a shell that already exists.
- **Customer side first, then the restaurant's back office.** The storefront (looks, photos, smart search) is finished before the staff features. That is also the better moment to connect your ClickStream Analytics project: its data about searches and clicks will be much more interesting once mood search exists.
- **Easy wins before the hard concepts.** Phase 2.6 gives quick visible progress; Phase 3 and Phase 4 are the two heavy ideas, and each gets its own lesson first.
- You can swap Phase 3 and Phase 4 if you would rather have the kitchen screen first. Nothing depends on the other.

## Everything stays free
Free pieces only: pgvector (free), the small embedding model (free, runs locally), Motion (free), free-licence photos. Nothing here needs a paid service. The only optional outside account is a free Stripe test key.

## Decisions made
- **Photos:** placeholder art first. Thumbnails and the big dish view get built now; real photos are swapped in later by replacing files (stored in the project, resized, not hot-linked).
- **Roles:** four roles, with a "Who are you?" gateway as the first screen (Phase 2.5). CUSTOMER, KITCHEN (cooks, kitchen screen only), STAFF (counter / front-of-house), MANAGER.
