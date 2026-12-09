import path from "path";
import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
  },
  // En développement (pnpm dev), les appels /api partent vers le back Spring Boot.
  server: {
    proxy: {
      "/api": "http://localhost:3000",
    },
  },
});
