import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

import type { Plugin } from 'vite'

const DEFAULT_API_BASE_URL = 'https://localhost:443/api/v2'

// Cabeceras seguras también en desarrollo (no bloquean vistas previas del IDE).
const DEV_SECURITY_HEADERS = {
    'X-Content-Type-Options': 'nosniff',
    'Referrer-Policy': 'no-referrer',
}

// Cabeceras adicionales solo para la versión compilada.
const BASE_SECURITY_HEADERS = {
    ...DEV_SECURITY_HEADERS,
    'X-Frame-Options': 'DENY',
    'Permissions-Policy': 'camera=(), microphone=(), geolocation=(), payment=()',
    'Cross-Origin-Opener-Policy': 'same-origin',
}

/**
 * Content-Security-Policy de la aplicación compilada. `frame-ancestors` solo
 * es válido como cabecera HTTP, no en una etiqueta <meta>.
 */
function contentSecurityPolicy(apiBaseUrl: string, withFrameAncestors: boolean): string {
    // A same-origin path such as /api/v2 is already covered by 'self'.
    const apiSource = apiBaseUrl.startsWith('/') ? '' : ` ${new URL(apiBaseUrl).origin}`
    const directives = [
        "default-src 'self'",
        "script-src 'self'",
        "style-src 'self'",
        "img-src 'self' data: blob:",
        // MapLibre dibuja en un Worker creado desde un blob y lee los PMTiles del propio servidor.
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

/** Inserta la CSP como <meta> en el index.html de producción. */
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

/** La URL sin las barras del final, sin una expresión regular que pueda retroceder. */
function withoutTrailingSlashes(url: string): string {
    let end = url.length

    while (end > 0 && url[end - 1] === '/') end--

    return url.slice(0, end)
}

/**
 * La imagen que se ve al compartir un enlace. Las redes piden una URL absoluta: se toma de `VITE_SITE_URL` (sin barra
 * final) y, si no se da, se deja la ruta relativa, que sirve para ver la etiqueta pero no para la vista previa.
 */
function socialImage(siteUrl: string): Plugin {
    const url = `${withoutTrailingSlashes(siteUrl)}/og-image.png`
    const tags = [
        { property: 'og:image', content: url },
        { property: 'og:image:width', content: '1200' },
        { property: 'og:image:height', content: '630' },
        { property: 'og:image:alt', content: 'TrainFyre: información para moverte mejor.' },
        { name: 'twitter:image', content: url },
    ]

    return {
        name: 'trainfyre:social-image',
        transformIndexHtml: () => tags.map(attrs => ({ tag: 'meta', attrs, injectTo: 'head' as const })),
    }
}

export default defineConfig(({ mode }) => {
    const env = loadEnv(mode, process.cwd(), 'VITE_')
    const apiBaseUrl = env.VITE_API_BASE_URL || DEFAULT_API_BASE_URL

    return {
        plugins: [react(), cspMeta(apiBaseUrl), socialImage(env.VITE_SITE_URL || '')],
        // MapLibre crea su trabajador como módulo: se empaqueta con sus dependencias en un solo fichero.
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
            headers: {
                ...BASE_SECURITY_HEADERS,
                'Content-Security-Policy': contentSecurityPolicy(apiBaseUrl, true),
            },
        },
    }
})
