import { defineConfig } from 'vitest/config'

/*
 * The code that calls the API against the real development server, which has to be running (see docs/EXECUTION.md). Node only
 * trusts its certificate if NODE_EXTRA_CA_CERTS has the path of the file.
 */
export default defineConfig({
    test: {
        environment: 'node',
        testTimeout: 20_000,
        include: ['tests/server/**/*.test.ts'],
        // One after another: they share the session, and the server limits how many people can sign in at the same time
        fileParallelism: false,
        env: {
            VITE_API_BASE_URL: process.env.VITE_API_BASE_URL || 'https://localhost:443/api/v2',
            VITE_PAGE_SIZE: '2',
        },
    },
})
