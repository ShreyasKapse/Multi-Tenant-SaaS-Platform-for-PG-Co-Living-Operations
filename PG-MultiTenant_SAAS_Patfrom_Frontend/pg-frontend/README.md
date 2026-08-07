# PG Manager — Frontend (Phase 6: Razorpay checkout)

React + TypeScript + Vite + Tailwind. Auth, routing, the app shell and design system
(Phase 4); PGs/Rooms/Tenants/Payments/Users CRUD (Phase 5); online rent collection via
Razorpay Checkout (Phase 6).

## Setup

```bash
npm install
cp .env.example .env   # optional — leave VITE_API_BASE_URL blank to use the dev proxy
npm run dev
```

Runs on `http://localhost:5173`. The Vite dev server proxies `/api/*` to
`http://localhost:8083` (see `vite.config.ts`), so the backend must be running locally
on port 8083 (matches `server.port` in the backend's `application.properties`), with
`RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` / `RAZORPAY_WEBHOOK_SECRET` set for the
payment flow to work (test-mode keys are fine — see the backend's `PROJECT_ROADMAP.md`
Phase 3).

> I could not run `npm install` / `npm run build` in the sandbox this was built in — no
> network access to the npm registry. Please run the install + a `npm run build` locally
> to confirm everything resolves before building on top of it.

## What's here

- **`src/context/AuthContext.tsx`** — login/register/logout, current-user state, backed by
  `GET /api/auth/me`.
- **`src/api/axios.ts`** — attaches the JWT to every request, clears the session and
  redirects to `/login` on a 401.
- **`src/routes/ProtectedRoute.tsx`** — route guard, optionally restricted by role.
- **`src/layout/AppShell.tsx`** — sidebar + topbar, nav items filtered by the current
  user's role.
- **`src/components/ui/`** — `Button`, `Input`, `Card`, `Modal` — the design system.
- **`src/pages/`**:
  - `Login.tsx`, `Register.tsx` — auth
  - `Dashboard.tsx` — real stats from `/api/dashboard` (occupancy bar, rent collected)
  - `Pgs.tsx`, `Rooms.tsx`, `Tenants.tsx`, `Users.tsx` — full CRUD
  - `Payments.tsx` — payment history per tenant, **plus Razorpay checkout**: recording a
    payment offers a choice between "Cash / already received" (writes straight to
    `PAID`) and "Collect online (Razorpay)", which opens Checkout.js and only marks the
    payment `PAID` after the signature is verified server-side.
- **`src/api/razorpay.ts`** + **`src/utils/razorpay.ts`** — order creation/verification
  client, and a singleton loader for the `checkout.js` script tag (no npm package needed;
  Razorpay ships Checkout.js as a script, not a module).

## Razorpay flow, end to end

1. User picks "Collect online" and fills month/year/amount, submits.
2. Frontend calls `POST /payments/razorpay/order` → backend creates a Razorpay order and
   a `PENDING` `Payment` row, returns `razorpayOrderId` + the **publishable** key id (never
   the secret — that stays server-side).
3. Frontend loads `checkout.js` (once, cached) and opens the widget with that order.
4. On success, the widget's `handler` calls `POST /payments/razorpay/verify` with the
   signature; only a valid signature flips the payment to `PAID`.
5. If the modal is dismissed before completing, the `PENDING` row stays as-is — the UI
   tells the user to delete it and retry rather than silently losing it.
6. Independently, Razorpay's webhook can also confirm the same order (handles the
   browser-closes-before-verify case) — both paths are idempotent, whichever lands first
   wins, the second is a no-op.

## Design system

Grounded in the actual subject — a PG is a physical world of room keys and rent
registers — rather than a generic dashboard skin:

- **Color:** ink `#1E2235`, paper `#F1EEE7`, marigold accent `#D98E2B`, teal `#2B7A78`,
  danger `#B4483C`, success `#2F855A` (see `tailwind.config.js`)
- **Type:** Fraunces (display/headings), Inter (body/UI), IBM Plex Mono with tabular
  figures for rent amounts (`.figure` class in `src/styles/index.css`)
- **Signature:** the sidebar nav reads as a keyring — a vertical rule with nav items as
  hanging tags, the active tag tilts and lights up marigold. Cards (`.ledger-card` /
  the `Card` component) carry a small die-cut index tab at the top-left corner, color-coded
  via the `tab` prop (`accent` / `teal` / `danger`) — now driven by real payment status.

## Known gaps to close before Phase 8 (production)

- **Session storage** is `localStorage` for the JWT — simplest option through Phase 6;
  worth revisiting for httpOnly cookies if XSS exposure matters for your deployment.
- **Payments page is per-tenant, not a global feed** — matches what the backend actually
  exposes (`GET /payments/tenant/{id}`, no "all payments across all tenants" endpoint
  exists). A cross-tenant payments dashboard would need a new backend endpoint first.
- No dedicated printable receipt view yet — payment cards show amount/method/status,
  but there's no receipt/invoice page a tenant could download.

Resolved in earlier phases (kept here only so this doesn't look newly-fixed without a
paper trail): CORS was missing → added in Phase 4/5; public registration accepted
`SUPER_ADMIN` → locked server-side in Phase 4; `GET /api/tenants` and `/search` leaked
every owner's tenants cross-tenant → scoped in Phase 5; `User.password` was leaking into
JSON responses → `@JsonIgnore`'d in Phase 5.
