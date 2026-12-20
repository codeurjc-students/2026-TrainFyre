import { useSyncExternalStore } from 'react'

import {
    cachedGeometry,
    cachedLine,
    cachedMap,
    cachedMapBySource,
    catalogComplete,
    catalogSnapshot,
    getGeometry,
    getMap,
    getMapBySource,
    loadFirstSummaries,
    mapCacheVersion,
    resolveLines,
    subscribeMapCache,
} from '../api'
import { useResource } from './useResource'

import type { IncidenceDetails, NetworkLine, TransportMap, TransportMapSummary } from '../model'

type AffectedNetwork = IncidenceDetails['affectedNetwork']

/**
 * Metadatos de mapas (sin líneas) para el buscador. Llegan por páginas: `data` crece mientras se
 * siguen pidiendo en segundo plano y `loadingMore` avisa de que aún faltan.
 */
export function useMapSummaries() {
    const resource = useResource('map-summaries', () => loadFirstSummaries())
    const grown = useSyncExternalStore(subscribeMapCache, catalogSnapshot)
    const complete = useSyncExternalStore(subscribeMapCache, catalogComplete)
    const first = resource.data as readonly TransportMapSummary[] | undefined
    const data = grown.length > (first?.length ?? 0) ? grown : first

    return {
        ...resource,
        // Con el listado ya en memoria no hay estado de carga: se muestra al instante.
        loading: resource.loading && grown.length === 0,
        data: data as TransportMapSummary[] | undefined,
        loadingMore: Boolean(data) && !complete && !resource.error,
    }
}

/**
 * Un mapa con sus líneas; sin `id` no hay nada que cargar. Se pide una vez y queda en la caché: si ya
 * está en memoria se devuelve en el primer render, sin pasar por el estado de carga.
 */
export function useMap(id: string | undefined) {
    const resource = useResource(
        id ? `map:${id}` : 'map:none',
        () => (id ? getMap(id) : Promise.resolve(undefined)),
        { keepPrevious: true },
    )
    const hit = id ? cachedMap(id) : undefined

    return hit && !resource.data ? { ...resource, data: hit, loading: false } : resource
}

function networkKey(networks: readonly AffectedNetwork[]): string {
    return [...new Set(networks.map(network => `${network.provider}/${network.mapExternalId}`))].sort((a, b) => a.localeCompare(b)).join(',')
}

/**
 * Los mapas completos a los que se refieren esas incidencias, para poner nombres. Solo se piden los que
 * aparecen y que no estén ya en la caché; los que no existen se omiten (se mostrará su identificador).
 */
export function useNetworksOf(networks: readonly AffectedNetwork[]) {
    const key = networkKey(networks)
    const resource = useResource(`network:${key}`, async () => {
        const unique = new Map(networks.map(network => [`${network.provider}/${network.mapExternalId}`, network]))
        const settled = await Promise.allSettled(
            [...unique.values()].map(network => getMapBySource(network.provider, network.mapExternalId)),
        )

        return settled.flatMap(result => (result.status === 'fulfilled' ? [result.value] : [])) as TransportMap[]
    })
    const hits = [...new Map(networks.map(network => [`${network.provider}/${network.mapExternalId}`, network])).values()]
        .map(network => cachedMapBySource(network.provider, network.mapExternalId))

    // Si todos los mapas ya están en memoria, los nombres están disponibles en el primer render.
    return hits.every(Boolean) ? { ...resource, data: hits as TransportMap[], loading: false } : resource
}

/**
 * Función que da la línea de cada identificador numérico en cuanto está en la caché. Pone en marcha la
 * búsqueda de las que faltan; mientras tanto devuelve `undefined` y se vuelve a pintar al llegar cada mapa.
 */
export function useLineLabels(ids: readonly number[]): (id: number) => NetworkLine | undefined {
    const key = [...new Set(ids)].sort((a, b) => a - b).join(',')

    useResource(`lines:${key}`, () => resolveLines(ids))
    useSyncExternalStore(subscribeMapCache, mapCacheVersion)

    return id => cachedLine(id)
}

/**
 * El trazado real de las líneas de un mapa. Solo se pide si `enabled` (el mapa puede estar plegado en el móvil) y
 * si el mapa tiene alguna línea con trazado; si ya está en memoria se devuelve en el primer render.
 */
export function useGeometry(id: string | undefined, enabled: boolean) {
    const wanted = enabled && id !== undefined
    const resource = useResource(
        wanted ? `geometry:${id}` : 'geometry:none',
        () => (wanted ? getGeometry(id) : Promise.resolve(undefined)),
    )
    const hit = wanted ? cachedGeometry(id) : undefined

    return hit && !resource.data ? { ...resource, data: hit, loading: false } : resource
}
