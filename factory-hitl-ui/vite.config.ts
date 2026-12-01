import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

/**
 * The page a request link opens. Only /api/hitl reaches the factory, here as through nginx, so the
 * page cannot call the admin or run APIs.
 */
const factory = { "/api/hitl": "http://127.0.0.1:8080" };

/**
 * The headers ops/cloudfoundry/hitl/nginx.conf sends with the built page. The preview sends them as
 * well, so a test holds the bundle to the same policy; the dev server cannot, as Vite inlines a script.
 */
const production = {
  "Content-Security-Policy":
    "default-src 'self'; base-uri 'none'; object-src 'none'; form-action 'self'; frame-ancestors 'none'",
  "Referrer-Policy": "no-referrer",
  "X-Content-Type-Options": "nosniff",
  "X-Robots-Tag": "noindex",
};

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5174,
    proxy: factory,
  },
  preview: {
    port: 5174,
    proxy: factory,
    headers: production,
  },
});
