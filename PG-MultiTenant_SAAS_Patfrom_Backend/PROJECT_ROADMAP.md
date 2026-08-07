# PG Management SaaS Platform — Phase-wise Development Roadmap

Decisions locked in: **Razorpay** for payments, **DB-backed token blacklist** for logout.

Each phase ends with a "Test before moving on" checklist. Don't start the next phase until the current one passes.

---

## Phase 1 — Backend: Complete CRUD for every model *(this session)*
**Scope:** Pg, Room, Tenant, Payment, User — add whatever's missing (get-by-id, update, delete) so every model has full Create / Read / Update / Delete, consistently ownership-scoped and role-checked.

Also fixed while in here (found during review):
- `TenantServiceImpl.searchTenant()` called a repository method that only existed as a **commented-out line** — the project would not have compiled as-is. Added the real method.
- Standardized new endpoints on `ApiResponse<T>` responses and the existing `ResourceNotFoundException` / `UnauthorizedException` (they existed but weren't being used anywhere).
- Added `@EnableMethodSecurity` + `@PreAuthorize` so admin-only endpoints (user management) are actually enforced by role, not just "any logged-in user."

**Test before moving on:**
- `mvn clean compile` succeeds
- Manually hit each new endpoint with Postman/curl (create → get → update → delete) for Pg, Room, Tenant, Payment, User
- Confirm a non-owner gets 401/403 when touching someone else's PG/Room/Tenant/Payment
- Confirm SUPER_ADMIN-only user endpoints reject a normal OWNER token

---

## Phase 2 — Auth hardening: real logout + token lifecycle
**Scope:**
- `blacklisted_tokens` table (or `token_blacklist`) storing the JWT's unique id (`jti`) + expiry.
- Add a `jti` claim to every issued token in `JwtService`.
- `POST /api/auth/logout` — reads the current token, stores its `jti` + expiry in the blacklist, clears security context.
- `JwtAuthenticationFilter` checks the blacklist before trusting a token.
- Scheduled cleanup job to purge expired blacklist rows (`@Scheduled`), so the table doesn't grow forever.
- (Optional, recommended) short-lived access token (e.g. 15–30 min) + a refresh token — but you asked to keep this lighter, so this is parked for later unless Phase 2 testing shows session lifetime is a problem.

**Test before moving on:**
- Login → call a protected endpoint → works
- Logout → same token on the same endpoint → 401
- Wait past expiry (or fake a short expiry in test config) → confirm blacklist cleanup doesn't error
- Two tabs/sessions: logging out of one token doesn't kill a second valid token for the same user (unless you want single-session — flag if you do)

---

## Phase 3 — Payment gateway integration (Razorpay) ✅ delivered
**Scope:**
- Razorpay Java SDK, order creation endpoint (`POST /api/payments/razorpay/order`) — creates a Razorpay order for a tenant's due rent.
- Payment verification endpoint (`POST /api/payments/razorpay/verify`) — verifies signature, then marks the `Payment` row as PAID with the Razorpay payment id stored.
- Webhook endpoint for Razorpay to confirm payment status asynchronously (handles the case where the browser closes before the frontend can call verify).
- Extend `Payment` entity: `razorpayOrderId`, `razorpayPaymentId`, `paymentMethod` (ONLINE/CASH/MANUAL).
- Keep the existing manual "addPayment" path for cash/offline entries — online payment is additive, not a replacement.
- Razorpay key/secret moved to environment variables, never committed.

**Test before moving on:**
- Use Razorpay **test mode** keys, run a full test-card/test-UPI payment
- Confirm signature verification rejects a tampered payload
- Confirm webhook updates a payment even if the frontend "verify" call is skipped (simulate by not calling verify)
- Confirm a manual/cash payment still works unaffected

---

## Phase 4 — React frontend: foundation ✅ delivered
**Scope:**
- Vite + React + TypeScript project, React Router, Axios instance with JWT interceptor (attaches token, redirects to login on 401).
- Auth pages: Login, Register.
- Global layout: sidebar/topbar shell, role-aware navigation (SUPER_ADMIN vs OWNER vs TENANT see different menus).
- Protected route wrapper + auth context (token, user, logout wired to the Phase 2 logout endpoint).
- Design system basics: color tokens, typography, button/input/card components — the "high-end" look starts here, not later.

Backend additions that came with this phase (the foundation needed them):
- `GET /api/auth/me` — login only ever returned a token with no user info, but a role-aware shell needs to know who's logged in and what role they have.
- CORS config (`SecurityConfig`) — nothing existed before this; needed for the frontend to call the API directly (the dev proxy sidesteps this locally, but a deployed frontend on a different origin needs it). Defaults to the Vite dev origin, override via `CORS_ALLOWED_ORIGINS`.
- Closed a real gap: public `/api/auth/register` accepted any role including `SUPER_ADMIN`. Now restricted to self-registerable roles (OWNER, PROPERTY_MANAGER, WARDEN, TENANT) — `SUPER_ADMIN`/`SECURITY`/`HOUSEKEEPING` must be granted by an existing admin via `/api/users`.
- Session storage currently uses `localStorage` for the token (see `pg-frontend/README.md`) — simplest option for this phase; worth revisiting for httpOnly cookies before Phase 8 if XSS exposure is a concern for your deployment.

**Test before moving on:**
- Register + login flow works end-to-end against the real backend
- Refreshing the page keeps you logged in (calls `/api/auth/me` on load)
- Logging out actually invalidates the token (calls Phase 2's endpoint) and redirects to login
- Route guard blocks direct URL access to protected pages when logged out
- Try registering with role `SUPER_ADMIN` directly via curl/Postman (bypassing the frontend dropdown) — should now be rejected
- Confirm the frontend can call the API with CORS if you ever run it off the dev proxy (e.g. `npm run build && npm run preview` against the real backend origin)

---

## Phase 5 — React frontend: core feature modules ✅ delivered
**Scope, one vertical slice at a time (build + wire + test each before the next):**
1. Dashboard (uses `/api/dashboard`) — stat cards, occupancy chart
2. PG management — list/create/edit/delete PGs
3. Room management — list/create/edit/delete rooms per PG, occupancy indicator
4. Tenant management — list/create/edit/delete tenants, search, pagination (matches backend's existing paginated endpoint)
5. Payment history — list/create/edit/delete manual payments per tenant

**Test before moving on (per slice):**
- Full CRUD works from the UI against the real API
- Form validation mirrors backend validation (no silent 400s)
- Loading/error/empty states all render sensibly

Backend fixes that came with this phase (found while wiring the frontend to real endpoints):
- **Password hash leak** — `User` had no `@JsonIgnore` on `password`. Any response nesting a `User` (e.g. `Pg.owner`, and transitively `Room`/`Tenant`/`Payment`) was serializing the bcrypt hash into JSON. Fixed.
- **Cross-tenant data leak** — `GET /api/tenants` and `/api/tenants/search` had no ownership scoping at all: any authenticated user (including a `TENANT`-role account) could list or search *every tenant across every PG owner on the platform*. Both now scope through the requester's own PGs → rooms → tenants.
- A related latent bug: the paginated endpoint's default sort field was `"name"`, which doesn't exist on `Tenant` (it's `fullName`) — would have thrown at runtime the first time someone hit the default. Fixed.
- Added a **Users** management page to the frontend — wasn't in the original Phase 5 plan, but the nav already linked to `/users` for `SUPER_ADMIN` with nothing behind it. Now backed by the admin CRUD from Phase 1 (list/edit-role/delete; self-delete blocked in the UI to match the backend rule).

---

## Phase 6 — React frontend: Razorpay checkout UI ✅ delivered
**Scope:**
- "Pay Now" button on a tenant's due payment → calls Phase 3's order endpoint → opens Razorpay Checkout.js widget → on success calls verify endpoint → updates UI.
- Payment status badges (Paid/Pending/Failed), receipt view.

**What actually shipped, and one deliberate scope call:**
- The "Record Payment" modal now has a method choice (Cash vs. "Collect online (Razorpay)"), only shown when creating a new payment (editing an existing one just adjusts month/year/amount, matching what the backend's update endpoint supports).
- Checkout.js is lazy-loaded from Razorpay's CDN on first use (`utils/razorpay.ts`), not bundled — no new npm dependency needed.
- The Razorpay `key_id` used to open Checkout.js comes straight from the order-creation response (it's a public identifier, not a secret — `key_secret` never leaves the backend) — no separate frontend env var needed.
- **Deliberately did not build a "retry/resume" flow for an existing PENDING online payment.** Reusing an old `razorpay_order_id` safely would need backend support the current API doesn't have (there's no endpoint that returns enough state to resume cleanly, and creating a second order for the same row isn't something `verifyPayment` accounts for). Instead: a dismissed/failed checkout leaves a `PENDING`/`FAILED` row with a note in the UI to delete it and record a fresh payment. Simpler and honest about what's actually supported — flagging this in case you want a proper resume flow added as a follow-up (would need a small backend addition).
- Verification failures are surfaced as a persistent page-level banner, not just a toast — since "Razorpay says paid but our signature check failed" is exactly the kind of thing that shouldn't be easy to miss.

**Test before moving on:**
- End-to-end test payment from the UI in Razorpay test mode (test card or test UPI)
- Close the Checkout.js widget without paying — confirm a `PENDING` row appears with the "delete and retry" note, not a false success
- Tamper with something client-side to force a bad signature (or use Razorpay's documented test failure cards) — confirm the verification-failure banner shows and the row does **not** flip to `PAID`
- Confirm editing an existing payment (month/year/amount) still works and doesn't expose the method choice
- Confirm a plain Cash payment still records instantly with no Razorpay popup involved

---

## Phase 7 — Cross-cutting: testing & QA pass ✅ delivered (needs local run to confirm)
**Scope:**
- Backend: JUnit + Mockito unit tests for every service method (happy path + unauthorized + not-found); `@SpringBootTest` integration tests for auth flow and one full CRUD flow.
- Frontend: component tests (Vitest/RTL) for forms and route guards; one Cypress/Playwright end-to-end smoke test (login → create PG → create room → create tenant → pay → logout).
- Fix whatever these tests surface before Phase 8.

**What's actually covered** (not literally "every service method" — scoped to the highest-value/highest-risk paths given the size of the codebase by this point):
- `AuthServiceImplTest` — register (incl. the SUPER_ADMIN self-registration block), login, logout/blacklisting
- `PgServiceImplTest` — ownership scoping, update, delete-blocked-while-rooms-exist
- `RoomServiceImplTest` — capacity guard on update, delete-blocked-while-tenants-exist
- `TenantServiceImplTest` — **the regression test for the Phase 5 cross-tenant leak fix**: asserts `getAllTenants`/`searchTenant` never call the unscoped repository methods and only ever query through the requester's own PGs → rooms
- `UserServiceImplTest` — self-delete blocked, delete-blocked-while-owning-PGs
- `AuthFlowIntegrationTest` / `PgCrudIntegrationTest` — real `@SpringBootTest` + MockMvc through the actual security filter chain and a real DB (`@Transactional`/`@Rollback` auto-cleans up), covering the full auth flow and one full CRUD + cross-owner-isolation flow
- Found and fixed two things just by setting this up: the default `contextLoads()` smoke test was in the wrong Java package (`com.demo` vs `com.pgmanagement`) and would have failed the moment anyone ran it; `pom.xml` was missing `spring-boot-starter-test` (verified Spring Boot 4.1's modular starter naming is legitimate, not a typo, before touching it)
- Frontend: `Login.test.tsx`, `ProtectedRoute.test.tsx` (Vitest + RTL, added as new dev dependencies + config)
- One Playwright e2e smoke test (`e2e/smoke.spec.ts`) covering exactly the flow specified above, using Cash payments (Razorpay Checkout automation is out of scope for a fast smoke test — see `e2e/README.md`)

**Not covered — left as follow-up work, not silently skipped:**
- `PaymentServiceImpl`, `RazorpayServiceImpl`, `JwtService`/`TokenBlacklistService`, `DashboardServiceImpl` have no dedicated unit tests yet
- No component tests yet for the Pgs/Rooms/Tenants/Payments/Users CRUD pages themselves, or for the Razorpay checkout flow
- `PgServiceImpl.addPg()`/`getMyPgs()` use `SecurityContextHolder` directly rather than an injected email param (inconsistent with the rest of the codebase) — this makes them awkward to unit test without `MockedStatic`; flagged rather than fixed here since it's a design inconsistency, not a bug

**Test before moving on:**
- `mvn test` — confirm the backend suite passes (the integration tests need the same running Postgres instance the app normally uses)
- `npm test` — confirm the Vitest suite passes
- `npm run test:e2e` (after `npx playwright install chromium`, with both servers running) — confirm the smoke test passes
- Fix anything either suite surfaces before Phase 8. None of this was executed in the environment it was written in (no network/DB/browser access there) — treat first-run failures as equally likely to be a real bug this test caught, or a small mismatch in the test code itself; both are useful signal.

---

## Phase 8 — Production readiness
**Scope:**
- Externalize all secrets (DB password, JWT secret, Razorpay keys) to environment variables — `application.properties` currently has the DB password hardcoded, fix this here at the latest, ideally sooner.
- CORS configuration for the real frontend origin (currently no CORS config exists at all, which means the React app won't be able to call the API from a different origin/port until this is added).
- Dockerfile for backend, build pipeline for frontend, basic deployment docs.
- HTTPS, rate limiting on auth endpoints, basic logging/monitoring.

---

### Why this order
Backend CRUD (Phase 1) has to be solid before any UI is built on top of it — otherwise the frontend gets built against endpoints that shift under it. Logout (Phase 2) and payments (Phase 3) are backend-only and independent of each other, but both need to exist before the frontend features that depend on them (Phase 4 needs logout, Phase 6 needs payments). Testing is called out per-phase *and* gets a dedicated cross-cutting pass at the end (Phase 7) because integration issues between modules only show up once everything exists together.
