import { defineConfig, devices } from "@playwright/test";

// Runs against a live frontend + backend, not a mocked environment — see e2e/README.md
// for setup. This is intentionally a real end-to-end smoke test, not a component test.
export default defineConfig({
  testDir: "./e2e",
  fullyParallel: false,
  retries: 0,
  reporter: "list",
  use: {
    baseURL: "http://localhost:5173",
    trace: "retain-on-failure",
  },
  projects: [
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
  // Uncomment once both servers are set up to start automatically:
  // webServer: [
  //   { command: "npm run dev", cwd: __dirname, port: 5173, reuseExistingServer: true },
  // ],
});
