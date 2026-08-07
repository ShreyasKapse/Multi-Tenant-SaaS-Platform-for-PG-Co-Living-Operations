import { test, expect } from "@playwright/test";

// Full-stack smoke test — needs the real backend running (see e2e/README.md).
// Deliberately sticks to Cash payments here, not Razorpay Checkout: driving a real
// payment gateway's hosted widget from Playwright needs Razorpay test-mode
// automation helpers, which is out of scope for a fast CI smoke test. The Razorpay
// path is covered by the Phase 6 manual testing guide instead.

test("core flow: register, create a PG/room/tenant, record a payment, logout", async ({ page }) => {
  const unique = Date.now();
  const email = `smoke-${unique}@example.com`;

  // --- Register ---
  await page.goto("/register");
  await page.getByLabel("Full name").fill("Smoke Test Owner");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mobile number").fill("9876543210");
  await page.getByLabel("Password").fill("Secret@123");
  // Role select defaults to "PG Owner" — leave as-is.
  await page.getByRole("button", { name: /^sign in$|create account|register/i }).click();

  // --- Login ---
  await expect(page).toHaveURL(/\/login/);
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password").fill("Secret@123");
  await page.getByRole("button", { name: /sign in/i }).click();
  await expect(page).toHaveURL(/\/dashboard/);

  // --- Create a PG ---
  await page.getByRole("link", { name: "PGs" }).click();
  await page.getByRole("button", { name: "+ Add PG" }).click();
  await page.getByLabel("PG name").fill("Smoke Test PG");
  await page.getByLabel("Address").fill("1 Test Street");
  await page.getByLabel("City").fill("Pune");
  await page.getByLabel("State").fill("Maharashtra");
  await page.getByLabel("Pincode").fill("411001");
  await page.getByRole("button", { name: "Add PG", exact: true }).click();
  await expect(page.getByText("Smoke Test PG")).toBeVisible();

  // --- Create a Room ---
  await page.getByRole("link", { name: "Rooms" }).click();
  await page.getByRole("button", { name: "+ Add Room" }).click();
  await page.getByLabel("Room number").fill("101");
  await page.getByLabel("Capacity (beds)").fill("2");
  await page.getByLabel("Rent (₹/month)").fill("8000");
  await page.getByRole("button", { name: "Add Room", exact: true }).click();
  await expect(page.getByText("Room 101")).toBeVisible();

  // --- Create a Tenant ---
  await page.getByRole("link", { name: "Tenants" }).click();
  await page.getByRole("button", { name: "+ Add Tenant" }).click();
  await page.getByLabel("Room").selectOption({ label: /Smoke Test PG.*101/ });
  await page.getByLabel("Full name").fill("Smoke Test Tenant");
  await page.getByLabel("Phone").fill("9876500000");
  await page.getByLabel("Email").fill(`tenant-${unique}@example.com`);
  await page.getByLabel("Aadhaar number").fill("123456789012");
  await page.getByRole("button", { name: "Add Tenant", exact: true }).click();
  await expect(page.getByText("Smoke Test Tenant")).toBeVisible();

  // --- Record a cash payment ---
  await page.getByRole("link", { name: "Payments" }).click();
  await page.getByRole("button", { name: "+ Record Payment" }).click();
  await page.getByLabel("Cash / already received").check();
  await page.getByLabel("Month").selectOption("January");
  await page.getByLabel("Year").fill(String(new Date().getFullYear()));
  await page.getByLabel("Amount (₹)").fill("8000");
  await page.getByRole("button", { name: "Record Payment", exact: true }).click();
  await expect(page.getByText("PAID")).toBeVisible();

  // --- Logout ---
  await page.getByRole("button", { name: /log ?out/i }).click();
  await expect(page).toHaveURL(/\/login/);

  // Confirm the session is really gone, not just client-side routing
  await page.goto("/dashboard");
  await expect(page).toHaveURL(/\/login/);
});
