import { useMap, useMapSummaries, useNetworksOf } from './useMapCatalog'

import type { LineAddress, NetworkLine, TransportMap } from '../model'

function isMapOf(map: TransportMap, address: LineAddress): boolean {
    return map.provider === address.provider && map.externalId === address.mapExternalId
}

/** The line that the address asks for, if it is of this map; one that does not exist is ignored. */
export function lineOf(map: TransportMap | undefined, address: LineAddress | undefined): NetworkLine | undefined {
    if (!map || !address || !isMapOf(map, address)) return undefined

    return map.lines.find(line => line.externalId === address.lineExternalId)
}

/** The chosen map or, if the address has a line of another one, that other one. */
function useWantedMap(chosenId: string | undefined, address: LineAddress | undefined) {
    const chosen = useMap(chosenId)
    const elsewhere = address !== undefined && !(chosen.data && isMapOf(chosen.data, address))
    const others = useNetworksOf(elsewhere ? [{ ...address, lineExternalIds: [] }] : [])

    return elsewhere
        ? { data: others.data?.[0] ?? chosen.data, loading: others.loading }
        : { data: chosen.data, loading: chosenId !== undefined && chosen.loading }
}

/**
 * The list of maps and the map on screen: the one of the line of the address, the chosen one or the first one. The
 * first two are requested apart because they may not be yet among the first pages of the list, which arrive little by
 * little.
 */
export function useChosenMap(chosenId: string | undefined, address: LineAddress | undefined) {
    const catalog = useMapSummaries()
    const { data: wanted, loading } = useWantedMap(chosenId, address)
    const wantedId = wanted?.id ?? chosenId
    const known = wanted && catalog.data?.some(candidate => candidate.id === wanted.id)
    const maps = catalog.data && wanted && !known ? [wanted, ...catalog.data] : catalog.data
    const current = maps?.find(candidate => candidate.id === wantedId) ?? (loading ? undefined : maps?.[0])

    return { catalog, maps, current }
}
