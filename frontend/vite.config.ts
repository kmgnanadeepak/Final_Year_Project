/// <reference types="vitest" />
import react from '@vitejs/plugin-react'
import path from 'node:path'
import { defineConfig } from 'vite'

const backend = process.env.VITE_BACKEND_URL ?? 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { '@': path.resolve(__dirname, 'src') } },
  server: { fs: { allow: [__dirname, path.resolve(__dirname, '../samples/projects')] }, port: 5173, proxy: { '/api': { target: backend, changeOrigin: true }, '/swagger-ui': { target: backend, changeOrigin: true }, '/v3': { target: backend, changeOrigin: true } } },
  build: { sourcemap: false, chunkSizeWarningLimit: 900 },
  test: { environment: 'jsdom', globals: true, setupFiles: ['./src/test/setup.ts'], css: false, exclude: ['tests/e2e/**', 'node_modules/**'] },
})
