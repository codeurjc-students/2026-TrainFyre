import { vi } from 'vitest'

/**
 * Value of a simulated resource: the map catalogues and the week of the followed lines arrive empty and the detail of a map, without data; the other
 * resources return `fallback`.
 */
export function resourceData(key: string, fallback: unknown): unknown {
    if (key.startsWith('network') || key === 'map-summaries' || key.startsWith('last-week')) return []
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

/** The value that `useIncidences` returns, to simulate a paged list at each moment of its download. */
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
