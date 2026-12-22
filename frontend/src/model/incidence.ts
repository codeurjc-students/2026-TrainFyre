import { localInput } from './datetime'
import { isUuid } from './validation'

import type { Filters, Incidence, Page, TransportMap } from './types'

export function normalizeIncidence(raw: Incidence): Incidence {
    if (
        !isUuid(raw.id) ||
        !raw.affectedNetwork ||
        !raw.occurrence ||
        !raw.description ||
        !raw.classification ||
        !Array.isArray(raw.affectedNetwork.lineExternalIds)
    ) {
        throw new Error('La API devolvió una incidencia incompleta.')
    }

    const { provider, mapExternalId, lineExternalIds } = raw.affectedNetwork

    if (
        typeof provider !== 'string' ||
        typeof mapExternalId !== 'string' ||
        !lineExternalIds.every(id => typeof id === 'string')
    ) {
        throw new Error('La API devolvió identificadores externos no válidos.')
    }

    return raw
}

export function filterIncidences(rows: Incidence[], filters: Filters): Incidence[] {
    return rows.filter(row => {
        const date = localInput(row.occurrence.timestamp).slice(0, 10)
        const description =
            `${row.description.name} ${row.description.summary}`.toLocaleLowerCase('es')

        return (
            (!filters.text || description.includes(filters.text.toLocaleLowerCase('es'))) &&
            (!filters.map || row.affectedNetwork.mapExternalId === filters.map.trim()) &&
            (!filters.line.length || filters.line.some(line => row.affectedNetwork.lineExternalIds.includes(line))) &&
            (!filters.severity || row.classification.severity === filters.severity) &&
            (!filters.cause || row.classification.cause === filters.cause) &&
            (!filters.from || date >= filters.from) &&
            (!filters.to || date <= filters.to)
        )
    })
}

/** Which map and which lines are filtering the list, with names; `undefined` if they do not filter by network. */
export function describeFilter(filters: Filters, maps: readonly TransportMap[]): string | undefined {
    const map = maps.find(candidate => candidate.externalId === filters.map)
    const lines = filters.line.map(id => map?.lines.find(line => line.externalId === id)?.shortName ?? id)
    const mapName = filters.map ? (map?.name ?? `Mapa ${filters.map}`) : undefined
    const lineText = lines.length === 1 ? `línea ${lines[0]}` : `líneas ${lines.join(', ')}`

    if (mapName && lines.length) return `${mapName}, ${lineText}`

    return mapName ?? (lines.length ? lineText.replace(/^./, first => first.toUpperCase()) : undefined)
}

/** What has been downloaded so far of the list of incidences, which arrives by pages. */
export interface IncidenceStream {
    readonly rows: readonly Incidence[]
    /** Total that the server announces; it is known from the first page. */
    readonly total: number
    readonly nextPage: number
    readonly complete: boolean
}

export const EMPTY_STREAM: IncidenceStream = { rows: [], total: 0, nextPage: 0, complete: false }

/** Adds a page to what was downloaded, without repeating incidences, and says whether there is nothing left to request. */
export function appendIncidencePage(stream: IncidenceStream, page: Page<Incidence>): IncidenceStream {
    const seen = new Set(stream.rows.map(row => row.id))
    const added: Incidence[] = []

    for (const raw of page.content) {
        const item = normalizeIncidence(raw)

        if (!seen.has(item.id)) {
            seen.add(item.id)
            added.push(item)
        }
    }

    const rows = [...stream.rows, ...added]

    if (!page.content.length && rows.length < page.totalElements) {
        throw new Error('El listado cambió durante la descarga o la paginación es inconsistente. Actualiza la consulta.')
    }

    const complete = !page.content.length || rows.length >= page.totalElements

    if (!complete && !added.length) {
        throw new Error('El backend repitió una página. Se ha detenido la descarga para evitar un bucle.')
    }

    return { rows, total: page.totalElements, nextPage: stream.nextPage + 1, complete }
}

/**
 * Sorts the incidences that match. With `keepPositions`, the ones already shown keep their place and the new ones are
 * added behind, sorted among themselves: this way what someone is reading does not move.
 */
export function mergeOrder(
    previous: readonly string[],
    matching: readonly Incidence[],
    compare: (a: Incidence, b: Incidence) => number,
    keepPositions: boolean,
): Incidence[] {
    if (!keepPositions) return [...matching].sort(compare)

    const byId = new Map(matching.map(item => [item.id, item]))
    const kept = previous.flatMap(id => byId.get(id) ?? [])
    const shown = new Set(kept.map(item => item.id))

    return [...kept, ...matching.filter(item => !shown.has(item.id)).sort(compare)]
}
