import { vi } from 'vitest'

/**
 * Valor de un recurso simulado: los catálogos de mapas llegan vacíos y el detalle de un mapa,
 * sin datos; el resto de recursos devuelven `fallback`.
 */
export function resourceData(key: string, fallback: unknown): unknown {
    if (key.startsWith('network') || key === 'map-summaries') return []
    if (key.startsWith('map:')) return undefined

    return fallback
}

interface StreamOptions {
    readonly rows?: readonly unknown[]
    readonly total?: number
    readonly loading?: boolean
    readonly loadingMore?: boolean
    readonly error?: string
    readonly partialError?: string
    readonly updatedAt?: Date
    readonly refreshing?: boolean
    readonly refreshError?: string
}

/** El valor que devuelve `useIncidences`, para simular un listado por páginas en cada momento de su descarga. */
export function incidenceStream({ rows = [], total, loading = false, loadingMore = false, error = '', partialError = '', updatedAt, refreshing = false, refreshError = '' }: StreamOptions = {}) {
    return {
        rows,
        total: total ?? rows.length,
        loading,
        loadingMore,
        error,
        partialError,
        updatedAt,
        refreshing,
        refreshError,
        reload: vi.fn(),
        resume: vi.fn(),
    }
}
