import { defineConfig, devices } from "@playwright/test";

/**
 * Microsoft Playwright for the admin UI. The dev server is this suite's own, on 4173, so a person
 * using 5173 is left alone. The API is answered by the tests, which is what the browser calls.
 *
 * FACTORY_LIVE=1 also serves the UI on 5173, the origin the factory allows, and runs the live
 * spec against the factory on 8080. The judge there is the one the factory was started with.
 */
const live = process.env.FACTORY_LIVE === "1";

export default defineConfig({
  testDir: "./tests",
  fullyParallel: true,
  forbidOnly: process.env.CI === "true",
  retries: process.env.CI === "true" ? 1 : 0,
  reporter: process.env.CI === "true" ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: "http://127.0.0.1:4173",
    trace: "on-first-retry",
  },
  webServer: live
    ? [
        {
          command: "npm run dev -- --host 127.0.0.1 --port 4173 --strictPort",
          url: "http://127.0.0.1:4173",
          reuseExistingServer: process.env.CI !== "true",
        },
        {
          command: "npm run dev -- --host 127.0.0.1 --port 5173 --strictPort",
          url: "http://127.0.0.1:5173",
          reuseExistingServer: process.env.CI !== "true",
        },
      ]
    : {
        command: "npm run dev -- --host 127.0.0.1 --port 4173 --strictPort",
        url: "http://127.0.0.1:4173",
        reuseExistingServer: process.env.CI !== "true",
      },
  projects: [
    {
      name: "chromium",
      testIgnore: /live\.spec\.ts/,
      use: { ...devices["Desktop Chrome"] },
    },
    ...(live
      ? [
          {
            name: "live",
            testMatch: /live\.spec\.ts/,
            retries: 0, // A retry would submit a second real workflow.
            use: { ...devices["Desktop Chrome"], baseURL: "http://127.0.0.1:5173" },
          },
        ]
      : []),
  ],
});
