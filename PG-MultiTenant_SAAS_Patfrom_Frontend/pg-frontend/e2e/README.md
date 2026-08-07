# End-to-end smoke test

`e2e/smoke.spec.ts` drives a real browser against the real frontend + backend — it's
not mocked. It covers: register → login → create a PG → create a room → create a
tenant → record a cash payment → logout → confirm the session is actually gone.

It deliberately does **not** exercise Razorpay Checkout — automating a real hosted
payment widget from Playwright needs Razorpay's own test-mode automation hooks, which
is more setup than a fast smoke test warrants. That path is covered by the Phase 6
manual testing guide instead.

## One-time setup

```bash
npm install
npx playwright install chromium   # downloads the browser binary Playwright drives
```

## Running it

Both servers need to be running first (the `webServer` auto-start in
`playwright.config.ts` is commented out on purpose, since it also needs the backend,
which Playwright can't start on its own):

```bash
# terminal 1 — backend
cd ../PG-MultiTenant_SAAS_Patfrom
mvn spring-boot:run

# terminal 2 — frontend
cd pg-frontend
npm run dev

# terminal 3 — the test itself
npm run test:e2e
```

Add `--headed` to watch it run in a real browser window, or `--debug` to step through
it: `npx playwright test --headed`.

## Notes

- Uses a timestamp-based unique email each run, so it's safe to re-run repeatedly
  without cleaning up test data first — though it will leave a "Smoke Test Owner"
  account, PG, room, and tenant in your database every time it runs. Fine for a local
  dev DB; point this at a disposable database if you wire it into CI.
- If a selector fails after you change page copy or button labels, that's usually a
  sign the test needs updating alongside the UI change, not that something's broken —
  the test intentionally targets visible, user-facing text (labels, button names)
  rather than test-id attributes, so it doubles as a check that the UI itself still
  reads sensibly.
- I could not actually run this end-to-end in the sandbox this was built in (no
  browser automation available there) — please run it locally per above and treat the
  first run as validating the test itself, not just the app.
