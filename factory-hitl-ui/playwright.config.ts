import { defineConfig, devices } from "@playwright/test";

/**
 * Microsoft Playwright for the request page. The dev server is this suite's own, on 4174, so the
 * admin UI's 4173 and a person's 5174 are left alone; the built page, with production's headers,
 * is on 4175. The factory is answered by the tests.
 */
export default defineConfig({
  testDir: "./tests",
  fullyParallel: true,
  forbidOnly: process.env.CI === "true",
  retries: process.env.CI === "true" ? 1 : 0,
  reporter: process.env.CI === "true" ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: "http://127.0.0.1:4174",
    trace: "on-first-retry",
  },
  webServer: [
    {
      command: "npm run dev -- --host 127.0.0.1 --port 4174 --strictPort",
      url: "http://127.0.0.1:4174/r",
      reuseExistingServer: process.env.CI !== "true",
    },
    {
      command: "npm run build && npm run preview -- --host 127.0.0.1 --port 4175 --strictPort",
      url: "http://127.0.0.1:4175/r",
      reuseExistingServer: process.env.CI !== "true",
    },
  ],
  projects: [
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
});
