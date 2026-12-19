import {
  defineConfig,
  devices,
} from '@playwright/test'

/*
 * Los e2e prueban la versión compilada (vite build + vite preview) en un puerto propio: sin compilación bajo demanda,
 * que hacía fallar pruebas al azar con la máquina cargada, con la CSP real y sin reutilizar por error un servidor de
 * desarrollo abierto con código de otra rama.
 */
const PORT = 4173
const BASE_URL = `http://localhost:${PORT}`

export default defineConfig({
  testDir: './e2e',

  fullyParallel: true,

  forbidOnly: !!process.env.CI,

  retries: process.env.CI ? 1 : 0,

  reporter: 'list',

  use: {
    baseURL: BASE_URL,
    trace: 'retain-on-failure',
  },

  projects: [
    {
      name: 'chromium',
      use: {
        ...devices['Desktop Chrome'],
      },
    },
  ],

  webServer: {
    command: `npx vite build && npx vite preview --port ${PORT} --strictPort`,
    url: BASE_URL,
    reuseExistingServer: false,
    timeout: 180_000,
  },
})
