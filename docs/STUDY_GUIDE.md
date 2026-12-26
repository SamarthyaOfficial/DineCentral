# DineCentral Study Guide (plain English, no code)

How to use this: read one section at a time. After each one, close the page and try to say it out loud in your own words, in 2 or 3 sentences. If you get stuck, that is the exact spot to tell me about. Nobody is grading you.

This covers what we've built so far: the menu, logging in, ordering and paying, the role-based front door, the look and feel, and mood search.

---

## 1. The whole app as a real restaurant

Think of DineCentral as a restaurant with four parts:

| In the restaurant | In our app | Technology |
|---|---|---|
| The **menu card and dining room** that the customer sees and touches | The website in the browser | React |
| The **waiter** who takes your request to the back and brings back the answer | The backend server | Spring Boot |
| The **storeroom with ledgers** where everything is written down permanently | The database | PostgreSQL |
| The **doorman** who checks wristbands | The security part of the backend | Spring Security |

Two big ideas to hold on to:

1. **The website is never in charge.** A customer can poke around in their own browser and change anything they see. So the website only *asks*; the backend *decides*.
2. **The database is the memory.** If the server restarts, nothing is lost, because everything important is in the database.

**Say it back:** "What does each of the three main parts do, and why can't the website be in charge?"

---

## 2. What happens when you open the menu (a story in 6 steps)

You click the "Pizza" tile.

1. **The website asks the waiter:** "Please give me all the pizzas."
2. **The doorman glances at the request.** The menu is public, so he waves it through.
3. **The waiter's front desk (the *controller*)** hears the request. It only listens and hands things on. It makes no decisions.
4. **The manager (the *service*)** is where the actual decisions live. For the menu there are almost none. For orders there are many.
5. **The storeroom clerk (the *repository*)** is the only one who talks to the ledgers (the database). He fetches the pizza rows.
6. The answer travels back the same way, gets turned into a simple text format (JSON), and the website draws the cards on screen.

**Why split the backend into front desk, manager and clerk?** So each person has one job. If we change how data is stored, only the clerk changes. If we change a rule, only the manager changes. It keeps a growing app from turning into a tangle.

**Say it back:** "I click a category. What are the six steps, and what is each person's one job?"

---

## 3. Why the same thing exists in three shapes

A pizza exists in three forms, and beginners always ask why:

- **A row in the database table:** the official ledger entry.
- **An "entity" in the code:** the same entry, but as a Java object the code can work with.
- **A "DTO" in the answer to the website:** a copy shaped for display.

Analogy: the ledger in the storeroom has internal columns (supplier code, internal notes, cost price). The **menu card** you hand a customer shows only the name, description and price. The DTO is the menu card.

**What would go wrong without the menu card?** If you handed customers the raw ledger page, they would see things they shouldn't (for example, password hashes for users), and any time you reorganized the ledger, every customer's menu would break.

**Say it back:** "Why don't we send database objects straight to the website?"

---

## 4. Logging in: the wristband story

**Step A: Signing up.** You give an email and a password. The server **never writes your password down**. It runs it through a one-way scrambler (BCrypt) and stores only the scrambled result. Think of it as a meat grinder: easy to turn steak into mince, impossible to turn mince back into steak. When you log in later, the server grinds what you typed and compares the two mince piles. The scrambler is also deliberately *slow*, so if a thief steals the database, trying billions of guesses is too expensive.

**Step B: Logging in.** If the password matches, the doorman gives you a **wristband** (this is the *JWT*, a signed token). It says "Customer number 7, role: customer" and carries an expiry time and a stamp made by a stamping machine that only the restaurant owns.

**Step C: Every later visit.** You show your wristband. The doorman checks the stamp is genuine and not expired. He does **not** phone the office or look anything up. That is why it's called *stateless*: the doorman remembers nobody, the wristband itself is the proof.

**What if someone fakes a wristband?** They can't make the stamp without the owner's machine (the secret key), so the check fails.

**The honest downsides** (an interviewer likes it when you say these yourself):
- You can't cancel a wristband early. It is valid until it expires, so we make it expire in an hour.
- The browser keeps the wristband in a place that a malicious script on the page could read. That's a known trade-off we chose for simplicity.

**Two door answers to remember:**
- **401** means "I don't know who you are" (no wristband or a bad one).
- **403** means "I know you, but you're not allowed in here" (for example a customer trying to enter the manager's office).

**Role rule:** when you sign up, the *server* decides you are a customer. If the sign-up form allowed you to choose your own role, anyone could make themselves a manager.

**Say it back:** "Why don't we store passwords? What is the wristband and why can't it be forged?"

---

## 5. Ordering and paying: why the server does the maths

**The tempting mistake:** the website adds up the cart and sends "Total: $39" to the server. A cheeky customer changes it to $0.01 in their browser.

**What we do instead:**
1. The website sends only *what* you want and *how many* ("2 BBQ Chicken, 1 Diavola").
2. The server looks up the real prices in its own ledger and does the maths.
3. The server writes a **copy of each name and price onto the order line**. This is like writing the price on the receipt. If the menu price changes next week, last week's receipt must not change.

**All-or-nothing:** saving an order means saving the order *and* all its lines. This happens in one **transaction**, like a cashier who either completes the whole sale or tears up the receipt. You never end up with half an order.

**You can only see your own orders.** If you ask for someone else's order, we answer "not found" (not "forbidden"), so people can't even discover which order numbers exist.

**Order status is a one-way staircase:** waiting for payment, paid, being prepared, ready, completed. You can't jump from "ready" back to "waiting for payment". The staircase is written down in one place in the code.

**Paying, in 5 steps:**
1. The server creates the order (unpaid).
2. The server asks the payment company: "Please make a payment page for this order."
3. The browser goes to that page, and the customer pays there. (With Stripe, our server never sees the card number. That's the whole point.)
4. The browser comes back to our site saying "I paid!"
5. **Our server doesn't believe the browser.** It phones the payment company: "Was that really paid?" Only then does it mark the order as paid.

Analogy for step 5: someone hands you a note saying "I paid the bill, trust me." You check with the bank.

**Mock vs Stripe:** right now the "payment company" is a pretend one we wrote ourselves (so the project runs on any computer with no account). Stripe's code is written too but untested until you get a free test key. Both plug into the same socket (an *interface*), so the rest of the app doesn't know or care which one is used.

**Say it back:** "Why does the server recalculate prices, and why does it phone the payment company instead of believing the browser?"

---

## 6. The bug we found, in plain words

After paying, the page showed an error even though the payment had worked.

**What really happened:** the website accidentally sent the "I paid" message **twice at the same instant**. Two clerks both grabbed the same order card, saw "unpaid", and both tried to write "paid". The system has a safety rule: *the second clerk is stopped if the card changed since he picked it up.* (That's *optimistic locking*, a version number on the card.) The rule worked perfectly. The problem was that the stopped clerk then told the customer "error", even though the first clerk had already done the job.

**The lesson:** when the same request arrives twice, the second one should just say "already done, here it is" instead of failing. This is called being **idempotent** (doing it twice gives the same result as doing it once). Double-clicks, bad Wi-Fi and retries make this happen in real life.

**Why it's a good interview story:** it shows you test the real thing, find a problem the automatic tests missed, understand the cause, fix it properly, and then write a test to stop it coming back.

---

## 7. Tiny glossary (one line each)

- **Frontend:** the part that runs in the browser.
- **Backend:** the part that runs on the server.
- **API:** the list of requests the backend understands.
- **REST:** a tidy style for designing an API (nouns in the address, verbs like GET/POST).
- **JSON:** the plain-text format for sending data between them.
- **Database:** permanent organized storage. **Table:** one list inside it. **Row:** one entry.
- **Foreign key:** a column pointing at a row in another table (an order pointing at its customer).
- **Migration:** a numbered script that changes the database's shape, kept in git.
- **Transaction:** a group of changes that either all happen or none do.
- **Hash:** a one-way scramble. **Salt:** random extra added before scrambling.
- **Token / JWT:** a signed pass (the wristband).
- **Authentication:** proving who you are. **Authorization:** what you're allowed to do.
- **Idempotent:** safe to do twice.
- **Docker:** packs the database and backend so they run the same on any computer.
- **Test:** a small program that checks our program. **Unit test:** checks one small piece. **Integration test:** checks the pieces together with a real database.

---

## 8. Your three "say it back" tasks

Write or say your answers in your own words. Short is fine, and "I don't get this part" is a perfectly good answer.

1. In one minute, describe the journey of a click on a category tile.
2. In one minute, describe what happens from clicking "Pay now" to seeing "order is paid".
3. Pick any one idea from sections 4 to 6 that you'd like me to explain a different way.

---

## 9. The front door: "Who are you?" (Phase 2.5)

**What you see:** the first screen asks "Who are you?" with three doors: Customer, Restaurant team, Manager.

**The most important idea: the door is a hint, not a key.** Think of an office building with three entrances. Walking in through the "Manager" entrance does not make you a manager. At the reception desk they check your ID card, and the ID card (your account) says what you really are. Our website works the same way: after you sign in, the **server** tells the website your real role. If the role doesn't match the door (a customer at the manager door), the website politely turns you away and never keeps you logged in.

**Four kinds of ID card (roles):** customer, kitchen (cooks), staff (counter), manager.

**Each role gets its own "room":** its own title bar and menu. Customers see the shop. Kitchen, counter and manager each get their own area. They are placeholders for now ("coming in Phase 4"), but they already call real server addresses that are locked.

**Locked on the server, not just hidden:** hiding a button is like painting a door to look like a wall. Anyone can still push on it. So the server itself refuses (403, "you're known but not allowed") if the wrong role knocks on a locked address. We have a test that tries every role against every area (12 combinations) to prove it.

**Why employees have a branch:** a cook works at one particular restaurant location. The database enforces it: you cannot create a kitchen or counter account without a branch. Managers oversee all branches. That is what makes it a platform for a *chain* of restaurants.

**Say it back:** "I click the Manager door but my account is a customer account. What happens, and why?"

---

## 10. The look and feel (Phase 2.6)

- **Veg / non-veg switch:** the menu always knew which dishes were vegetarian. The switch just asks the server for "only veg" or "only non-veg" dishes, and the website remembers your choice for next time. Each dish has the familiar green or red square mark.
- **Dark mode:** instead of repainting every box, we keep one list of paint colours and swap the whole list when you flip the switch. It starts from your computer's own setting and remembers your choice. A tiny script runs *before* the page appears so you never see a white flash.
- **"3D" boxes:** this is an illusion. A faint light edge on top, a few soft shadows at different distances, and a small lift when you hover make boxes look raised. Buttons have a solid darker edge underneath and squash down when pressed. It switches itself off if your computer asks for "reduce motion".
- **Page slide:** when you change pages, the old one fades and slides left and the new one slides in. Also off for "reduce motion".
- **Dish photos:** each dish shows a small picture in the list and a big one on its own page, along with a longer description. For now the "picture" is placeholder art (a coloured tile with an emoji). When real photos exist, we just drop the files in a folder and tell the database their names. If a photo fails to load, the placeholder shows instead.

**Say it back:** "How can one switch turn the entire site dark without editing every box?"

---

## 11. Second bug story: the migration that failed on real data

When I added "kitchen and counter staff must belong to a branch" to the database, the backend refused to start on your computer. Why? A demo staff account from Phase 2 already existed, with no branch, and the new rule rejected it. The database (wisely) undid the change completely, so nothing was damaged.

**Why our tests didn't catch it:** the tests always start with a brand new empty database, where no such old account exists.

**The fix:** before adding the rule, give existing staff a branch. **The new test:** build a database in its old shape, add an old-style account, then upgrade it. Real systems have old data, so upgrades must be tested against old data.

---

## 12. Mood search: the "map of meanings" (Phase 3)

**What you can do now:** type "spicy", "sugar rush", "chatpata" or "something to cool me down" and get dishes that fit the *feeling*, even if those words never appear in the dish description. Each result says why it matched ("Matched: spicy, tangy").

**The idea, as a story.** Picture a huge map of a city, but the city is made of *meanings*. "Spicy", "fiery" and "hot sauce" live in one neighbourhood. "Dessert", "sweet" and "sugar rush" live in another. A small AI model is the mapmaker: give it any phrase and it tells you the phrase's address, written as a list of numbers (its coordinates). That list of coordinates is called an **embedding**.

**What happens, step by step:**
1. **Ahead of time (when the backend starts):** the mapmaker gives every dish an address, based on its name, description and taste words. We save those addresses in the database. (If a dish's text changes, only that dish is redone.)
2. **When you search:** the mapmaker gives *your words* an address.
3. **The database finds the nearest dishes** to that address. A database that can do "who lives closest?" is a **vector database**. Ours is normal Postgres plus a free add-on called **pgvector**.
4. We combine "how close" with "how many taste tags match", and show the best dishes with the reasons.

**Why not just search for words?** Plain word search for "spicy" misses a dish described as "fiery". Meaning search finds it. But plain word search is better when you know the dish's name, so both modes exist (Smart and Exact words).

**The honest weak spots (say these yourself in an interview):**
- The small model is trained mostly on English. "Chatpata" typed in English letters is nearly meaningless to it. So we keep a short **dictionary** that translates slang into taste words first ("chatpata" means spicy and tangy). It is a safety net, not magic.
- Every dish also has plain **taste tags** (spicy, creamy, crispy...). A dish with a matching tag always gets found, even if the map puts it a little far away. We found this the hard way: "creamy and cheesy" was missing the Quattro Formaggi pizza until we added the tag lookup next to the map lookup. Mixing both is called **hybrid search**.
- We drop weak matches, otherwise searching "spicy" ends with random dishes at the bottom of the list. The cut-off numbers were chosen by looking at real results, and they are easy to change.
- The model is small (about 25 MB). A bigger one understands more but needs more computer power. It runs inside our own backend: free, private, and no internet needed.

**Two real problems we hit:**
1. **A clash on Windows 11.** Windows already has its own copy of the AI runtime library, and loading a newer copy next to it crashed with "DLL initialization failed". We fixed it by choosing the same library generation Windows uses. The same pick works on Linux (Docker).
2. **Test database in a different timezone name.** Your computer says its timezone is "Asia/Calcutta" (an old name). A newer database image refused that name. We made tests always run in UTC, which behaves the same everywhere.

**Say it back:** "I type 'sugar rush'. In your own words, how does the website end up showing Chocolate Lava Cake?"

---

## 13. Live screens: the radio station (Phase 4)

**What you see:** a customer pays, and a moment later the order pops up on the kitchen screen without anyone refreshing the page. The cook taps "Start preparing", and the customer's own order page moves its progress bar by itself.

**The story.** The backend runs a little **radio station**. Each kitchen and each order is a **channel** ("branch 1", "order 42"). A screen that wants live news tunes in by opening a normal web request that the server simply *never finishes*; it keeps it open and writes a short line whenever something happens. This trick is called **Server-Sent Events (SSE)**.

**Three details worth knowing:**
- The radio only says "order 42 changed". It never says *what* the order contains. The screen then asks the normal, protected part of the app for the details. So secrets never travel on the radio, and if a message is missed the screen simply asks again when it reconnects.
- The radio only announces **after** the database has really saved the change, never before. Otherwise a screen could hear about something that then got undone.
- Every 25 seconds the server sends a silent "still here" line, so idle connections are not cut off.

**Why SSE and not WebSocket?** A WebSocket is a two-way phone call; SSE is a one-way radio. Everything we need is one-way (server tells screen). Actions like "Mark ready" are ordinary button presses sent separately, with all the usual checks. The radio is simpler. We wrote this down in decision 0012, including when you *would* pick a WebSocket (chat).

**Who may do what:** cooks can move an order from paid to preparing to ready. Counter staff can only hand a ready order over. A manager can do all of it. Customers can only watch their own order. A cook at the Downtown branch cannot even see Riverside's orders (the answer is "not found"). Pressing the same button twice is harmless. The kitchen screen only shows orders from the last 24 hours, so yesterday's leftovers don't pile up.

**The honest limit:** the radio lives inside one server's memory. With several servers, you would need a shared message system between them. That is a known next step, not something we pretend to have solved.

**Say it back:** "A customer pays. Walk me through how the kitchen screen learns about it."

---

## 14. Staff time and the database's promise (Phase 5)

**What it does:** kitchen and counter staff press **Clock in** and **Clock out** (always visible at the top). A "My time" page lists their recent sessions and upcoming shifts. Managers create employee accounts (this is how real staff logins come to exist), deactivate people who leave, plan shifts, and read each day's attendance report.

**The key idea: let the database make the promise.** "Nobody can be clocked in twice" is a rule we want to be *impossible* to break. We could check it in the program ("are you already in? no? ok"), but two quick taps on two devices can both pass that check at the same instant. So we also tell the **database**: "only one open session per person." The database enforces it for every possible request, forever. We have a test that taps six times at once and proves exactly one session is created. Think of it as the lock on the door: the sign saying "please don't enter twice" is polite, the lock is what really works.

**Smaller points:**
- Leaving employees are *deactivated*, not deleted, so their history stays. They can no longer log in, and an open clock session is closed for them.
- Managers can only create kitchen and counter accounts here, never other managers or customers.
- Shifts cannot overlap for the same person or end before they start.
- Honest limits: a deactivated person's existing login pass works until it expires (up to an hour); days are counted in UTC, so a real multi-timezone chain would need each branch's own timezone.

**Say it back:** "Why do we need a rule in the database when the program already checks?"

---

## 15. The dashboard and the cameras (Phases 6 and 7)

**The dashboard** answers the manager's questions: How many orders and how much money today? What are the best sellers? Which branch is doing better? Who is clocked in? How many orders are in the kitchen right now? Every number is computed by the **database itself** using counting and adding up (SQL "aggregates"), not by the program loading thousands of orders. That's the right tool: databases are built to answer questions about many rows. Only **paid** orders count as sales. A quiet day with no orders still appears in the chart as zero, instead of leaving a gap.

The sales chart is drawn with plain HTML and has a "Show as a table" option with the same numbers, so it also works for people using screen readers.

**The camera wall is simulated, and it says so on the screen.** There are no cameras and no video: each "feed" is an animation (a moving scan line, drifting shapes, a timestamp and a blinking REC light). It shows how a monitoring wall for several branches would be laid out. Real cameras would need video streaming, storage and privacy rules, which we do not attempt.

**Say it back:** "Where do the dashboard numbers come from, and why there?"

---

## 16. Real photos and why we list credits (Phase 3.5)

Photos came from **Wikimedia Commons**, a library of freely licensed pictures. "Free" does not mean "no rules": most require you to **credit the photographer**, so the site has a "Photo credits" page listing each photographer and licence. A computer script found candidates, but I looked at every one before using it, and replaced about a third because they showed the wrong dish, a child, or a brand name. Three dishes still have no good photo and show illustrated placeholders. All photos are saved inside the project (not linked from other websites), resized and compressed so pages stay fast.

---

## 17. How to talk about this project

**The 30-second version (say it in your own words):**
"DineCentral is a platform for a chain of restaurants. Customers browse a menu with real photos, can even search by mood like 'something spicy', order and pay, and watch their order progress live. Kitchen staff get a live screen, counter staff hand orders over, and managers see sales, staff and branches. It's built with Spring Boot, React and PostgreSQL, and one `docker compose` command starts it."

**If you have two minutes, tell it as a story:** a customer orders and pays (the server recalculates the price, never trusting the browser) → the kitchen screen lights up by itself → the cook taps through the stages → the customer watches the progress bar → the manager sees it all in the numbers.

**Things you built that are good to mention:**
- Security: passwords stored scrambled, login passes that cannot be forged, every area locked by role **on the server** (the door on the first screen is only a hint).
- The server decides money: prices are recalculated and saved on each order line.
- Live updates with a one-way "radio" (SSE).
- Mood search with a small AI model running locally, plus tags and a slang dictionary as a safety net.
- Rules enforced by the database (one clock-in per person, staff must belong to a branch).
- Tests that check the tricky parts: forged logins, other people's orders, two requests at once, upgrading a database that already has data.

**Say the limits yourself, before anyone asks (this makes you sound honest and senior):**
- Payments run on a built-in pretend gateway by default; real Stripe test mode is written but has not been run against Stripe yet (it needs a free test key).
- It runs on one machine with Docker. It is **not deployed**; `docs/DEPLOYMENT.md` explains how.
- Live updates work for one backend server; several servers would need a shared message system.
- The camera wall is a simulation.
- Mood search uses a small English-first model; slang works through a dictionary I wrote, which needs upkeep.
- Login passes cannot be cancelled early (they expire after an hour); there is no password reset or email.
- Three dishes have no photo yet; photos require credits.
- The food assistant's dish facts (sugar, salt, spice, allergens) are my estimates, not tested nutrition data; the AI part is optional and needs your own Anthropic key.
- Chat and live updates work on one backend server; several servers would need a shared message system (Redis or Postgres notifications).

**Say it back:** give the 30-second version out loud, then name three limits.

---

## 18. Order chat: a phone call instead of a radio (WebSocket)

**What you see:** after paying, a customer opens "Message the kitchen" on their order page and types "please make it less spicy". On the kitchen screen a small "new message" badge appears on that order. The cook opens the chat, replies, and the customer sees the answer instantly. When the order is handed over, the chat becomes read-only.

**The story.** The live screens in section 13 are a **radio**: the server broadcasts, the screens only listen. A chat needs both sides to talk, so we use a **phone call**, called a **WebSocket**: one connection that stays open, where either side can speak at any moment. This is the one place in the app where a phone call is truly better than a radio.

**Three details worth knowing:**
- **Introduce yourself first.** A browser cannot show its ID badge (the login token) in the way normal requests do, and putting it in the web address would leave it in log files. So the connection is useless until the first message says "I am this person, and I want order 42". If nobody introduces themselves within 10 seconds, the server hangs up.
- **The server is the bouncer.** Only the customer who owns the order, the kitchen and counter staff of that branch, and managers are let in. Everybody else gets the same answer as for an order that does not exist, so nobody can poke around by guessing order numbers.
- **Save first, then announce.** Every message is written to the database before anyone hears about it. The sender also receives it back from the server, so everybody sees the same saved message. If someone's connection drops, they reconnect and get the whole conversation again, so nothing is lost.

**Limits that protect the system:** 300 characters per message, 100 messages per order, no more than 8 messages in 10 seconds, and a chat is closed after the food is handed over.

**Say it back:** "Why do we use a WebSocket for the chat but not for the kitchen board?"

---

## 19. Several servers, and what Redis would do

Right now one backend server holds all the open connections (the radio listeners and the phone calls) in its memory. With one server this is perfect.

Imagine two servers instead. The customer is connected to server A, the kitchen tablet to server B. The customer sends a message to A. A knows nothing about the tablet, because it is connected to B. The message gets lost on the way.

**Redis is a message board both servers read.** When A receives a message, it pins a note "order 42: new message" on the board. Both servers watch the board, so B sees the note and passes it on to the tablet. The database still stores the real data; the board only carries the "something happened" nudge.

**Do we need it?** Not yet. One server handles thousands of open connections. You only add Redis when you run several servers, for example behind a load balancer or to update the app without downtime. There is a cheaper option, too: the PostgreSQL database we already have can pass such nudges between servers (it is called LISTEN/NOTIFY), so the first step might need no new software at all. The full plan is in `docs/SCALING.md`.

**Say it back:** "Why would a second server break the chat, and what would you add?"

---

## 20. Two ideas saved for later: calling the waiter, and a shared table cart

**Call the waiter (not built yet).** A customer taps one button, "Call waiter", on their table or order page. Staff screens show an alert immediately, with the table and the time. A staff member taps "On my way", and the customer's screen changes to "Someone is coming". It needs a WebSocket (a phone call) for two reasons: it must arrive instantly, and the customer needs an immediate reply that someone saw it, which is the "acknowledgement". It would reuse the chat plumbing from section 18. It also needs the app to know the table, for example through a table number the customer enters or a QR code on the table.

**Shared table cart (not built yet).** Four friends at one table each open the menu on their own phone, but they all add dishes to the same cart. When one person adds a pizza, the other three see it appear at once, and one person pays. This is "collaboration": many people changing the same thing at the same moment. The hard part is not the connection, it is the rules: two people changing the same dish at the same time, who is allowed to pay, and what happens when someone leaves. It is a great project, but bigger than the chat.

---

## 21. The food assistant: rules for safety, AI for words

**What you see:** a "Food assistant" page. You tick conditions such as diabetes, high blood pressure, acid reflux or a nut allergy (or just write "I have diabetes" in the message) and ask what to eat. You get dishes from our menu with the reason each one fits ("Low in sugar", "No nuts").

**The key idea: two locks, and only one of them is the AI.**
1. **The checklist (plain program code).** Each condition is a clear rule, like a pharmacist's checklist: for diabetes, only dishes low in sugar; for high blood pressure, only dishes low in salt; for a nut allergy, no dish that contains nuts. The program applies these rules to the whole menu and keeps only the dishes that pass all of them. This happens the same way every time, and it is tested.
2. **The AI helper (optional).** If you give the app an Anthropic key, Claude receives only the short list of dishes that already passed the checklist. It chooses from them and writes a friendly answer. Even then, the program checks that every dish it names really is on the approved list, and throws away anything else. If the AI is off, slow, or says something unusable, the app writes the answer itself from templates. So the feature never depends on the AI.

**Why this design?** An AI can be confidently wrong. For anything health-related we never let it decide what is safe. The AI is the polite waiter; the checklist is the kitchen's safety rules.

**Honest limits (say these out loud):**
- The numbers for each dish (how sugary, salty or spicy, which allergens) are my **estimates** from the dish descriptions, not tested nutrition data. A real restaurant must replace them with facts from its recipes.
- "Low sugar" for diabetes looks at sugar only, not total carbohydrates (pasta and pizza are carbohydrates).
- A kitchen can have cross-contamination, so the page always says: not medical advice, confirm allergies with staff.
- If the AI is on, what you type goes to Anthropic, a third party. The page says so, and nothing else about you (no name or email) is sent. Each person can ask 20 questions per 10 minutes, which also controls cost.
- Free-text detection is simple word matching ("I have diabetes", "allergic to nuts"). It leans toward being too careful, but it can miss unusual wording. The tick-boxes are the precise way to choose.

**Say it back:** "How do we stop the AI from recommending a dish with nuts to someone with a nut allergy?"

---

# Part Two: the whole app, inside and out

Sections 1 to 21 tell the story phase by phase. This part is the complete map: the architecture, every technology, and every idea, in one place. Where the two differ, this part is newer.

---

## 22. High-level architecture (the view from the roof)

```
   Customer's phone      Kitchen tablet       Manager's laptop
          \                    |                    /
           \      each runs the WEBSITE in a browser
            \                  |                  /
             +-----------------+-----------------+
                               |
            normal requests, live stream, chat socket
                               |
                     +---------v----------+
                     |      BACKEND       |  all the rules live here
                     |  (one Spring app)  |---------> Payment gateway (pretend, or Stripe test)
                     |  + small local AI  |---------> AI model for the assistant (optional)
                     +---------+----------+
                               |
                     +---------v----------+
                     |     DATABASE       |  the memory
                     | PostgreSQL+pgvector|
                     +--------------------+
```

**Three tiers.** The website shows things, the backend decides things, the database remembers things. The website is never trusted: anything it claims (a price, a role) is checked again by the backend.

**One backend, not many small ones.** This is called a **modular monolith**: one program, split inside into tidy areas (menu, orders, staff, chat). Splitting into separate programs (**microservices**) would add network failures and more things to run, with no benefit at this size.

**Three ways the website talks to the backend.**

| Way | Everyday picture | Used for |
|---|---|---|
| Ordinary request (**REST**) | Sending a letter and getting a reply | Menu, login, ordering, everything else |
| **Server-Sent Events** | A radio you only listen to | Kitchen and counter boards, order progress |
| **WebSocket** | A phone call | Customer and kitchen chat |

---

## 23. Every technology, and why it is here

**The website**

| Technology | What it does here |
|---|---|
| **TypeScript** | JavaScript with labels on every piece of data, so mistakes are caught before running |
| **React 19** | Builds screens from reusable pieces (components) that redraw when data changes |
| **React Router** | Gives each screen its own address without reloading the page (a **single-page application**) |
| **Vite** | Serves the site while developing and packs it into small files for release |
| **Tailwind CSS** | Styling by combining small ready-made classes; dark mode swaps the colour values |
| **Motion** | The gentle page transitions |
| **DM Sans, Playfair Display** | The two typefaces, shipped with the app |
| **Vitest and Testing Library** | Automated tests that click through screens in a simulated browser |
| **oxlint** | A checker that flags suspicious code |

**The backend**

| Technology | What it does here |
|---|---|
| **Java 21** | The language |
| **Spring Boot 3.5** | The framework: web server, wiring, settings |
| **Spring Web** | Receives requests and sends replies |
| **Spring Data JPA and Hibernate** | Translates between Java objects and database rows |
| **Spring Security** | Guards every address by login and role |
| **JJWT** | Creates and checks login passes (tokens) |
| **BCrypt** | Scrambles passwords one way, deliberately slowly |
| **Bean Validation** | Rejects bad input (empty name, too many items) |
| **Spring WebSocket** | The chat connection |
| **Flyway** | Applies database changes in order, once each |
| **Stripe Java** | Real payment pages, in test mode only |
| **LangChain4j + MiniLM + ONNX Runtime** | The small AI model that runs inside the backend for mood search |
| **Anthropic Java SDK** | Talks to Claude for the assistant |
| **springdoc / Swagger UI** | An automatic web page listing every address |
| **Actuator** | A health check address: "are you alive?" |
| **Maven** | Downloads libraries and builds the program |
| **JUnit, Mockito, Testcontainers** | Tests, including ones against a real throwaway database |

**Around them**

| Technology | What it does here |
|---|---|
| **PostgreSQL 16** | The database |
| **pgvector** | Lets PostgreSQL compare meanings (lists of numbers) |
| **Docker and Docker Compose** | Pack and start the backend and database the same way anywhere |
| **Git** | Keeps the history of every change |

---

## 24. Inside the backend (low level)

**Layers.** Every request passes through the same stations, like a restaurant:
1. **Security filter** (the doorman): reads the token and notes who you are.
2. **Controller** (the waiter): takes the request and checks its shape.
3. **Service** (the chef): applies the business rules.
4. **Repository** (the storeroom keeper): the only one who touches the database.

**DTOs** (data transfer objects) are the plates that go out to the customer: only chosen fields, so a password hash can never slip out. A **global error handler** turns every failure into the same tidy reply with a status number (400 bad input, 401 not logged in, 403 not allowed, 404 not found, 409 clash, 422 rule broken, 429 too many requests).

**The areas (packages)**

| Area | Responsibility |
|---|---|
| auth, user | Sign up, log in, tokens, profile, roles |
| menu, branch | Categories, dishes, branches |
| order, payment | Placing orders, the price rules, paying, history |
| fulfilment | Kitchen and counter actions, who may move an order |
| live | The radio station (live updates) |
| chat | The order chat |
| search | Mood search |
| assistant | Health-aware food assistant |
| staff | Employees, time clock, shifts, attendance |
| dashboard | Sales and activity numbers |
| config, common | Security setup and shared error types |

**Dependency injection:** no part builds its own helpers; Spring hands them over. That is why a test can hand in a fake AI or a fake clock.

---

## 25. The database (low level)

| Table | One row is | Connected to |
|---|---|---|
| users | A person (customer or staff) | a branch, for staff |
| branches | A restaurant location | |
| categories | Pizza, Pasta... | |
| menu_items | A dish, with taste words and its "meaning numbers" | a category |
| dish_diet | Spice, sugar, salt and allergens of a dish (estimates) | a dish |
| orders | One order | a customer and a branch |
| order_items | One line of an order, with the name and price **copied** at that moment | an order |
| order_messages | One chat message | an order and a sender |
| attendance | One clock-in to clock-out | a person and branch |
| shifts | One planned shift | a person and branch |

- **Primary key:** each row's unique number. **Foreign key:** a pointer to another row, which the database refuses to leave dangling.
- **Index:** like a book's index, so finding a customer's orders does not mean reading every order.
- **Constraints:** rules the database itself enforces: unique email (ignoring capitals), only one open clock-in per person, only known roles, staff must have a branch.
- **Migrations:** numbered change files. Applied ones are never edited; a new file is added instead.

---

## 26. The journeys (the working, end to end)

**Signing in.** You send email and password. The backend finds you, compares against the scrambled password, and returns a **token** (a signed pass, valid 60 minutes) naming who you are and your role. Every later request shows the pass. A forged or altered pass fails the signature check. A wrong email and a wrong password give the same message, so nobody can discover who has an account.

**Ordering and paying.** The cart lives in your browser. On "Pay", the backend receives only dish numbers and quantities, looks up real prices itself, and saves the order as *not paid*. The payment gateway takes you to pay. On return, the backend asks the gateway whether it really was paid, then marks it *paid*. Pressing confirm twice changes nothing.

**The order's life (a state machine).** Not paid, Paid, Preparing, Ready, Completed. Only forward steps are allowed. Cooks move it to Preparing and Ready; the cook, counter staff, manager or the customer can mark it collected.

**Live updates.** The kitchen screen keeps a stream open. After an order change is safely saved, the backend sends "order 42 changed", and the screen asks for fresh data.

**Chat.** The socket opens, the first message proves who you are and which order, the server checks you belong to it, sends the history, and then passes messages both ways. It also says whether the other side is online.

**Mood search.** "Something warm and comforting" is turned into numbers by the local model, compared with every dish's numbers, boosted for matching taste words, and the best are shown with the reason.

**Food assistant.** Conditions are read from your ticks and words, plain rules remove unsuitable dishes, the optional AI answers using only what remains, and the backend checks every dish it names.

**Order history.** Every order is stored permanently against the customer. The customer sees their own on the Account and My orders pages. The manager sees every order of every branch, 20 per page, filtered by branch and status.

**Staff day.** Clock in, work, clock out; the manager plans shifts and reads attendance and the dashboard.

---

## 27. Inside the website

- **Pages** are whole screens; **components** are reusable pieces (dish card, chat panel, avatar).
- **State** is what the screen currently knows. **Props** are what a piece is handed by its parent.
- **Context** shares things everywhere without passing them down by hand: who is logged in, the cart, the theme, the veg filter.
- **Hooks** are reusable behaviour: "load this data", "keep it live", "connect the chat".
- **Protected routes** hide pages from the wrong role. This is a convenience only; the backend is the real lock.
- **Code that decides things is kept apart from code that draws things** (the cart sums, the chat rules), so it is easy to test.
- **Where the browser remembers things:** the login is kept per tab, so a customer and a cook can be open side by side; the cart, theme and recently viewed dishes survive reloads.
- **Accessibility:** real buttons and labels, keyboard use, screen-reader text, a skip link.
- **Responsive design:** the same page rearranges from phone to wide screen.

---

## 28. Security ideas used

| Idea | Plain meaning |
|---|---|
| Authentication | Proving who you are |
| Authorisation | What you are allowed to do |
| Role-based access | Customer, Kitchen, Counter staff, Manager get different doors |
| Deny by default | Anything not listed as public needs a login |
| Password hashing and salt | Passwords are never stored readable |
| Signed tokens (JWT) | A pass that cannot be edited without being noticed |
| Stateless sessions | The server keeps no list of who is logged in; the pass carries it |
| Hiding existence | Someone else's order looks exactly like a missing one |
| Never trust the client | Prices, roles and ids are checked on the server |
| Input validation and length limits | Junk and giant inputs are refused |
| Rate limiting | Caps on chat messages and assistant questions |
| Secrets in settings | Keys live in `.env`, which is never committed |
| Origin check | Only our website may open the chat socket |

Not done yet: password reset, email verification, limiting wrong login attempts, cancelling a token early.

---

## 29. Keeping data correct

- **Transaction:** several changes that all succeed or all fail.
- **Optimistic locking:** each order has a version number; if two people change it at once, the second is told to retry.
- **Idempotency:** doing the same thing twice has the effect of doing it once.
- **Announce after commit:** nothing is broadcast until it is really saved.
- **Price snapshot:** an old receipt does not change when the menu price does.
- **Exact money:** decimal numbers, never the approximate kind.
- **Aggregates:** the database does the adding and counting for dashboards.
- **Pagination:** long lists come a page at a time.
- **N+1 problem:** asking the database once per row is slow; we fetch related rows together.
- **Time:** stored in one standard time zone (UTC). Per-branch time zones are not built.

---

## 30. Every AI idea in the app

**The two AIs.** A **small local model** (all-MiniLM-L6-v2) that only turns text into numbers, and a **large language model** (Claude, or a free-tier provider) that writes answers. We did not train or fine-tune anything; we use existing models.

| Idea | Plain meaning |
|---|---|
| Model | A program learned from huge amounts of data |
| Inference | Using a model to get an output |
| Embedding | A text turned into a list of 384 numbers that captures its meaning |
| Vector and cosine similarity | Treat the list as an arrow; arrows pointing the same way mean similar things |
| Semantic search | Finding by meaning, not matching letters |
| Vector index (HNSW) | A shortcut for finding the nearest arrows in a big menu |
| Hybrid retrieval | Meaning plus exact taste words; each matching word adds a small bonus |
| Threshold | Below a minimum score, show nothing rather than nonsense |
| Query expansion | A slang dictionary ("chatpata" means spicy and tangy) |
| Quantised model / ONNX | A shrunken model, and a standard format to run it without the internet |
| LLM | A model that writes text by predicting what comes next |
| Prompt and system prompt | The question, and the standing instructions we give first |
| Tokens | The word pieces a model reads and writes; you pay per token |
| Effort | How hard the model should think; we use low |
| Hallucination | A confident, made-up answer |
| Grounding | Giving the model our real menu so it has facts to answer from |
| Retrieval then generation | Pick the relevant facts first, then let the model write (the idea behind **RAG**) |
| Guardrails | Rules in code around the model: what it may recommend is enforced by us |
| Structured output | Asking for a fixed shape (reply plus dish numbers) so code can check it |
| Validation and fallback | Unusable or failed answers are replaced by the built-in one |
| Prompt injection | A user trying to talk the model out of its rules; it cannot add a dish we did not approve |
| Human oversight and honesty | Disclaimers, "ask staff", and saying the diet numbers are estimates |
| Privacy | Your name and email are never sent to the AI; what you type is |

---

## 31. Development ideas used

| Idea | Plain meaning |
|---|---|
| Phased delivery | Build a thin working slice, then add to it |
| Version control, branches, commits | Saved checkpoints; risky work happens on a side line |
| Unit test | Checks one rule alone |
| Integration test | Checks several parts together, with a real database |
| Component test | Checks a screen as a user would use it |
| Migration test | Checks a database change on data that already exists |
| Type checking and linting | Catching mistakes before running |
| Build | Turning source code into something runnable |
| Image, container, volume | The recipe's result, a running copy of it, and the storage that survives restarts |
| Multi-stage build | Build with heavy tools, ship only what is needed to run |
| Compose | One command starts several containers |
| Environment variables | Settings that differ per computer, outside the code |
| Dev proxy | In development, the website and backend appear as one address |
| Logging and health checks | How you find out what went wrong |
| Decision records | Short notes in `docs/decisions/` on why each choice was made |
| Graceful degradation | If a helper fails, the app still works, more simply |

Not set up yet: automatic testing on every push (**CI**), monitoring, backups.

---

## 32. Going live (done)

The code is on GitHub. **Render** builds one container from the `Dockerfile` (website inside the backend) and runs it next to a Render PostgreSQL database, both described in `render.yaml`. A push to the `main` branch rebuilds and replaces the live version. The website itself is served by **Vercel** (fast, never asleep) and talks to the Render backend; because the two addresses differ, the backend lists which websites it accepts (**CORS**). Users only open https://dine-central-delta.vercel.app. The free plan sleeps when idle. An Android **APK** (an app-shaped window onto the live site) is still to come.

## 33. Delivery and Google sign-in

**Google sign-in (single sign-on, SSO).** Google checks the person and gives the browser a signed **ID token**. Our backend checks Google's signature, that it has not expired and that it was made for our app, then issues its own login pass. We never see the Google password. It is for customers only. If a password account with the same email exists, it becomes a Google account and the old password stops working, because we never verified that email ourselves.

**Home delivery.** At checkout the customer picks pick-up or delivery; the server adds the fee. The order gets one extra stage: ready, **out for delivery**, delivered. A **rider** (a fifth role) sees open deliveries of their branch, accepts one, picks it up and marks it delivered; two riders cannot take the same one. The customer watches the progress and the rider's name.

**A third-party courier.** The app can also hand deliveries to **DoorDash Drive**: it sends the addresses, then asks every few seconds how the delivery is going (**polling**; the alternative, a **webhook**, is DoorDash calling us). Test mode sends no real rider, and this has not been tried with real keys.

**What is not built:** live payments, email verification and password reset, a rider map, table booking, calling a waiter, a shared group cart, more than one backend server, real cameras, verified nutrition data.

## 34. Where to go next

When you are comfortable with this map, we can turn each part into short interview answers in your own words, one at a time.
