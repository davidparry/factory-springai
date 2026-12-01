import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { defineConfig, type Connect, type Plugin } from "vite";
import react from "@vitejs/plugin-react";

const chaptersDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../docs/chapters");

/** Serves the generated chapters so a hover can open the one that documents a field. */
function chapters(): Plugin {
  const serve: Connect.NextHandleFunction = (req, res, next) => {
    const prefix = "/factory-chapters/";
    const url = req.url ?? "";
    if (!url.startsWith(prefix)) {
      next();
      return;
    }
    const rel = decodeURIComponent(url.slice(prefix.length).split("?")[0]);
    const file = path.resolve(chaptersDir, rel);
    if (rel.includes("..") || !rel.endsWith(".md") || !file.startsWith(chaptersDir + path.sep) || !fs.existsSync(file)) {
      res.statusCode = 404;
      res.end();
      return;
    }
    res.setHeader("Content-Type", "text/plain; charset=utf-8");
    fs.createReadStream(file).pipe(res);
  };
  return {
    name: "factory-chapters",
    configureServer(server) {
      server.middlewares.use(serve);
    },
    configurePreviewServer(server) {
      server.middlewares.use(serve);
    },
  };
}

export default defineConfig({
  plugins: [react(), chapters()],
  server: {
    port: 5173,
    proxy: {
      "/api": "http://127.0.0.1:8080",
    },
  },
});
