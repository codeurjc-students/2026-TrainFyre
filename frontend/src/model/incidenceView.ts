import { causeLabels, severityLabels } from './labels'

import type { Filters, IncidenceScope } from './types'

/** What the list of incidences shows: filters, how many pages and whether only the current ones appear. */
export interface IncidenceView {
    readonly filters: Filters
    /** Last page that is seen, starting at zero: the previous ones are seen too. */
    readonly page: number
    readonly onlyActive: boolean
}

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/
const HISTORY = 'historial'

function known(value: string | null, labels: Readonly<Record<string, string>>): string {
    return value && Object.hasOwn(labels, value) ? value : ''
}

function date(value: string | null): string {
    return value && ISO_DATE.test(value) && !Number.isNaN(Date.parse(value)) ? value : ''
}

function pageOf(value: string | null): number {
    const page = Number(value)

    return Number.isInteger(page) && page > 1 ? page - 1 : 0
}

/**
 * Reads the list from the address: on coming back from an incidence, reloading or sharing the link, the same is seen.
 * An unknown or misspelled value is ignored instead of leaving the list empty.
 */
export function readIncidenceView(params: URLSearchParams): IncidenceView {
    const provider = params.get('proveedor')?.trim() ?? ''
    const externalId = params.get('mapa')?.trim() ?? ''
    // One without the other does not say which map it is.
    const map = provider && externalId

    return {
        filters: {
            text: params.get('texto') ?? '',
            provider: map && provider,
            map,
            // The lines only make sense inside a map.
            line: map ? params.getAll('linea').filter(Boolean) : [],
            severity: known(params.get('gravedad'), severityLabels),
            cause: known(params.get('causa'), causeLabels),
            from: date(params.get('desde')),
            to: date(params.get('hasta')),
        },
        page: pageOf(params.get('pagina')),
        onlyActive: params.get('vista') !== HISTORY,
    }
}

/** Writes the list as parameters of the address, without the default values: the list without filters stays clean. */
export function writeIncidenceView({ filters, page, onlyActive }: IncidenceView): URLSearchParams {
    const params = new URLSearchParams()
    const single: [string, string][] = [
        ['texto', filters.text],
        ['proveedor', filters.provider],
        ['mapa', filters.map],
        ['gravedad', filters.severity],
        ['causa', filters.cause],
        ['desde', filters.from],
        ['hasta', filters.to],
    ]

    for (const [key, value] of single) {
        if (value) params.set(key, value)
    }

    for (const line of filters.line) params.append('linea', line)

    if (!onlyActive) params.set('vista', HISTORY)
    if (page > 0) params.set('pagina', String(page + 1))

    return params
}

/** What of the list is asked to the server; the other filters are applied to what it answers. */
export function scopeOf({ filters: { provider, map }, onlyActive }: IncidenceView): IncidenceScope {
    return {
        ...(map && { provider, mapExternalId: map }),
        ...(onlyActive && { current: true }),
    }
}

/** How many filters are set; several lines count as a single filter, and so do a map and its provider. */
export function activeFilters({ provider: _provider, ...filters }: Filters): number {
    return Object.values(filters).filter(value => value.length > 0).length
}
