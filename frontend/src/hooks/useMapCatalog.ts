import { useSyncExternalStore } from 'react'

import {
    cachedGeometry,
    cachedLine,
    cachedMap,
    cachedMapBySource,
    cachedMapStops,
    catalogComplete,
    catalogSnapshot,
    getGeometry,
    getMap,
    getMapBySource,
    getMapStops,
    loadFirstSummaries,
    mapCacheVersion,
    resolveLines,
    subscribeMapCache,
} from '../api'
import { useResource } from './useResource'

import type { IncidenceDetails, NetworkLine, TransportMap, TransportMapSummary } from '../model'

type AffectedNetwork = IncidenceDetails['affectedNetwork']

/**
 * Metadata of maps (without lines) for the search. They arrive by pages: `data` grows while more are requested in the
 * background and `loadingMore` says that some are still missing.
 */
export function useMapSummaries() {
    const resource = useResource('map-summaries', () => loadFirstSummaries(), { keepPrevious: true })
    const grown = useSyncExternalStore(subscribeMapCache, catalogSnapshot)
    const complete = useSyncExternalStore(subscribeMapCache, catalogComplete)
    const first = resource.data as readonly TransportMapSummary[] | undefined
    const data = grown.length > (first?.length ?? 0) ? grown : first

    return {
        ...resource,
        // With the list already in memory there is no loading state: it is shown instantly.
        loading: resource.loading && grown.length === 0,
        data: data as TransportMapSummary[] | undefined,
        loadingMore: Boolean(data) && !complete && !resource.error,
    }
}

/**
 * A map with its lines; without `id` there is nothing to load. It is requested once and stays in the cache: if it is
 * already in memory it is returned in the first render, without going through the loading state.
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
 * The complete maps those incidences refer to, to show names. Only the ones that appear and are not in the cache yet
 * are requested; the ones that do not exist are left out (their identifier will be shown).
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

    const known = hits.filter(hit => hit !== undefined) as TransportMap[]

    // If every map is already in memory, the names are available in the first render.
    if (known.length === hits.length) return { ...resource, data: known, loading: false }

    // The names already seen do not disappear while the ones of another network arrive.
    return { ...resource, data: resource.data ?? (known.length ? known : undefined) }
}

/**
 * Function that gives the line of each numeric identifier as soon as it is in the cache. It starts the search for the
 * missing ones; meanwhile it returns `undefined` and renders again when each map arrives.
 */
export function useLineLabels(ids: readonly number[]): (id: number) => NetworkLine | undefined {
    const key = [...new Set(ids)].sort((a, b) => a - b).join(',')

    useResource(`lines:${key}`, () => resolveLines(ids))
    useSyncExternalStore(subscribeMapCache, mapCacheVersion)

    return id => cachedLine(id)
}

/** A heavy part of a map: it is only requested with an `id` and, if it is already in memory, it is returned in the first render. */
function usePartOfMap<T>(name: string, id: string | undefined, get: (id: string) => Promise<T>, cached: (id: string) => T | undefined) {
    const resource = useResource(
        `${name}:${id ?? 'none'}`,
        () => (id === undefined ? Promise.resolve(undefined) : get(id)),
    )
    const hit = id === undefined ? undefined : cached(id)

    return hit && !resource.data ? { ...resource, data: hit, loading: false } : resource
}

/**
 * The real path of the lines of a map. It is only requested if `enabled` (the map may be folded on phones) and if the
 * map has some line with geometry.
 */
export function useGeometry(id: string | undefined, enabled: boolean) {
    return usePartOfMap('geometry', enabled ? id : undefined, getGeometry, cachedGeometry)
}

/** The stops of a map and of each of its lines; without `id` (no line is open) nothing is requested. */
export function useMapStops(id: string | undefined) {
    return usePartOfMap('stops', id, getMapStops, cachedMapStops)
}
