import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

import type { Plugin } from 'vite'

const DEFAULT_API_BASE_URL = 'https://localhost:443/api/v2'

// Security headers in development too (they do not block IDE previews).
const DEV_SECURITY_HEADERS = {
    'X-Content-Type-Options': 'nosniff',
    'Referrer-Policy': 'no-referrer',
}

// Additional headers only for the compiled version.
const BASE_SECURITY_HEADERS = {
    ...DEV_SECURITY_HEADERS,
    'Permissions-Policy': 'camera=(), microphone=(), geolocation=(), payment=()',
    'Cross-Origin-Opener-Policy': 'same-origin',
}

/**
 * Content-Security-Policy of the compiled application. `frame-ancestors` is only valid as an HTTP header, not in a
 * <meta> tag.
 */
function contentSecurityPolicy(apiBaseUrl: string, withFrameAncestors: boolean): string {
    // A same-origin path such as /api/v2 is already covered by 'self'.
    const apiSource = apiBaseUrl.startsWith('/') ? '' : ` ${new URL(apiBaseUrl).origin}`
    const directives = [
        "default-src 'self'",
        "script-src 'self'",
        "style-src 'self'",
        "img-src 'self' data: blob:",
        // MapLibre draws in a Worker created from a blob and reads the PMTiles of the server itself.
        "worker-src 'self' blob:",
        "child-src 'self' blob:",
        "font-src 'self' data:",
        `connect-src 'self'${apiSource}`,
        "object-src 'none'",
        "base-uri 'self'",
        "form-action 'self'",
    ]

    if (withFrameAncestors) directives.push("frame-ancestors 'none'")

    return directives.join('; ')
}

/** Inserts the CSP as a <meta> in the production index.html. */
function cspMeta(apiBaseUrl: string): Plugin {
    return {
        name: 'trainfyre:csp-meta',
        apply: 'build',
        transformIndexHtml: () => [
            {
                tag: 'meta',
                attrs: {
                    'http-equiv': 'Content-Security-Policy',
                    content: contentSecurityPolicy(apiBaseUrl, false),
                },
                injectTo: 'head-prepend',
            },
        ],
    }
}

/** Only the boxes can be shown inside another web, as the server of the application does. */
function previewHeaders(apiBaseUrl: string): Plugin {
    return {
        name: 'trainfyre:preview-headers',
        configurePreviewServer: server => {
            server.middlewares.use((request, response, next) => {
                const box = request.url?.startsWith('/insertar/') === true

                for (const [name, value] of Object.entries(BASE_SECURITY_HEADERS)) response.setHeader(name, value)
                response.setHeader('Content-Security-Policy', contentSecurityPolicy(apiBaseUrl, !box))
                if (!box) response.setHeader('X-Frame-Options', 'DENY')
                next()
            })
        },
    }
}

export default defineConfig(({ mode }) => {
    const env = loadEnv(mode, process.cwd(), 'VITE_')
    const apiBaseUrl = env.VITE_API_BASE_URL || DEFAULT_API_BASE_URL

    return {
        plugins: [react(), cspMeta(apiBaseUrl), previewHeaders(apiBaseUrl)],
        // MapLibre creates its worker as a module: it is bundled with its dependencies in a single file.
        worker: { format: 'es' as const },
        server: {
            host: 'localhost',
            port: 5173,
            strictPort: true,
            headers: DEV_SECURITY_HEADERS,
        },
        preview: {
            host: 'localhost',
            port: 5173,
            strictPort: true,
        },
    }
})
