/**
 * Valor de un recurso simulado: los catálogos de mapas llegan vacíos y el detalle de un mapa,
 * sin datos; el resto de recursos devuelven `fallback`.
 */
export function resourceData(key: string, fallback: unknown): unknown {
    if (key.startsWith('network') || key === 'map-summaries') return []
    if (key.startsWith('map:')) return undefined

    return fallback
}
