# Deploying DineCentral (guide only; nothing is deployed)

This project runs locally with Docker Compose. These are the steps and the choices for putting it online later on free tiers. No account was created and nothing was deployed.

## What has to run
| Piece | What it needs |
|---|---|
| Database | PostgreSQL 16 **with the pgvector extension** (see `db/Dockerfile`). |
| Backend | Java 21 container (`backend/Dockerfile`), about 512 MB of memory (the embedding model lives in the jar), single instance (see below). |
| Frontend | Static files from `npm run build` (the `dist/` folder), served by any static host. |

## Environment variables that MUST change in production
- `JWT_SECRET`: a long random value (32+ characters); never the dev default.
- `POSTGRES_PASSWORD` (and the database user): not the dev defaults.
- `APP_SEED_DEMO_USERS=false`: no demo accounts with a published password.
- `FRONTEND_URL`: the real site address (used for payment redirects).
- `PAYMENT_PROVIDER=stripe` and `STRIPE_SECRET_KEY=sk_test_...` (the backend refuses live keys by design; going live is a deliberate, separate change plus webhooks).

## Hosting options on free tiers (examples; check current terms)
- **Frontend:** Cloudflare Pages, Netlify or Vercel. The site calls `/api/...` on its own origin, so either put a reverse proxy in front (route `/api` to the backend) or set the API base address and enable CORS on the backend.
- **Backend:** a container host such as Fly.io or Render (free tiers sleep when idle and have small memory limits).
- **Database:** a hosted Postgres that supports pgvector, for example Neon or Supabase. Check that the `vector` extension can be enabled.

## Things to add before real customers
1. **HTTPS** everywhere (hosts above provide it). Consider httpOnly cookies + CSRF instead of a token in localStorage (decision 0007).
2. **Stripe webhooks** so paid orders are confirmed even if the customer closes the tab (decision 0008).
3. **A message bus** (Redis or Postgres LISTEN/NOTIFY) if you run more than one backend instance, so live updates reach every screen (decision 0012).
4. **Backups** of the database, and a migration process that runs before the new version starts.
5. **Login rate limiting**, password reset and email verification.
6. **Monitoring**: the `/actuator/health` endpoint exists; add log collection and alerts.
7. Per-branch **time zones** for reports (decision 0013).

## A safe first deployment checklist
- [ ] New secrets set in the host's environment (not in git).
- [ ] Demo accounts disabled; a real manager account created.
- [ ] `docker compose` file replaced by the host's own configuration.
- [ ] Smoke test: browse, sign up, order, pay (Stripe test card), kitchen screen updates live.
