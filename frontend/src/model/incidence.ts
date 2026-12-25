import { localInput } from './datetime'
import { normalizeText } from './mapSearch'
import { describeNetwork } from './network'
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

/**
 * Is the text in the name or in the summary, or is it the code of one of its lines, as it is shown? A number is always
 * whole: the 3 is not in «línea 32».
 */
function matchesText({ description, affectedNetwork }: Incidence, text: string, maps: TransportMap[]): boolean {
    const written = normalizeText(`${description.name} ${description.summary}`)
    const before = /^\d/.test(text) ? ' ' : ''
    const after = /\d$/.test(text) ? ' ' : ''

    return ` ${written} `.includes(before + text + after)
        || describeNetwork(affectedNetwork, maps).lines.some(line => normalizeText(line.label) === text)
}

/**
 * The incidences that match the filters that the server does not know; the map is already asked to it. `maps` gives the
 * codes of the lines to the search.
 */
export function filterIncidences(rows: Incidence[], filters: Filters, maps: TransportMap[] = []): Incidence[] {
    const text = normalizeText(filters.text)

    return rows.filter(row => {
        const date = localInput(row.occurrence.timestamp).slice(0, 10)

        return (
            (!text || matchesText(row, text, maps)) &&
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
    const map = maps.find(candidate => candidate.provider === filters.provider && candidate.externalId === filters.map)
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

/**
 * Adds a page to what was downloaded, without repeating incidences, and says whether there is nothing left to request.
 * The list can change while it downloads: one that arrives moves others to the next page, which repeats them, and one
 * that is deleted leaves the last page shorter or empty. Neither is a failure.
 */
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
    const requested = (stream.nextPage + 1) * page.size
    const complete = !page.content.length || rows.length >= page.totalElements || requested >= page.totalElements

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
