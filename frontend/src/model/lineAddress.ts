import type { NetworkLine, TransportMap } from './types'

/** Which line is on screen, by the identifiers of its provider: the ones of the application change if a map is created again. */
export interface LineAddress {
    readonly provider: string
    readonly mapExternalId: string
    readonly lineExternalId: string
}

/** The address of the home page with a line open; the parameters are the ones of the list of incidences. */
export function lineAddress(map: Pick<TransportMap, 'provider' | 'externalId'>, line: Pick<NetworkLine, 'externalId'>): string {
    return `/?${new URLSearchParams({ proveedor: map.provider, mapa: map.externalId, linea: line.externalId })}`
}

/** The line that the address asks for; if something is missing, none. */
export function readLineAddress(params: URLSearchParams): LineAddress | undefined {
    const [provider, mapExternalId, lineExternalId] = ['proveedor', 'mapa', 'linea'].map(name => params.get(name)?.trim())

    return provider && mapExternalId && lineExternalId ? { provider, mapExternalId, lineExternalId } : undefined
}
