import type { NetworkLine, TransportMap } from './types'

/** Which map or line is on screen, by the identifiers of its provider: the ones of the application change if a map is created again. */
export interface LineAddress {
    readonly provider: string
    readonly mapExternalId: string
    /** Without it, the address is the one of the whole map. */
    readonly lineExternalId?: string
}

type MapSource = Pick<TransportMap, 'provider' | 'externalId'>

/** The parameters that say a map or a line; they are the ones of the list of incidences. */
export function addressParams(map: MapSource, line?: Pick<NetworkLine, 'externalId'>): URLSearchParams {
    return new URLSearchParams({ proveedor: map.provider, mapa: map.externalId, ...(line && { linea: line.externalId }) })
}

/** The address of the home page with a map. */
export function mapAddress(map: MapSource): string {
    return `/?${addressParams(map)}`
}

/** The address of the home page with a line open. */
export function lineAddress(map: MapSource, line: Pick<NetworkLine, 'externalId'>): string {
    return `/?${addressParams(map, line)}`
}

/** The map and the line that the address asks for; without a map, nothing. */
export function readLineAddress(params: URLSearchParams): LineAddress | undefined {
    const [provider, mapExternalId, lineExternalId] = ['proveedor', 'mapa', 'linea'].map(name => params.get(name)?.trim())

    return provider && mapExternalId ? { provider, mapExternalId, ...(lineExternalId && { lineExternalId }) } : undefined
}
