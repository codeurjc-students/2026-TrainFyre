import { localInput } from './datetime'
import { isUuid } from './validation'

import type { Filters, Incidence, TransportMap } from './types'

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

/** Qué mapa y qué líneas están filtrando el listado, con nombres; `undefined` si no filtran por red. */
export function describeFilter(filters: Filters, maps: readonly TransportMap[]): string | undefined {
    const map = maps.find(candidate => candidate.externalId === filters.map)
    const lines = filters.line.map(id => map?.lines.find(line => line.externalId === id)?.shortName ?? id)
    const mapName = filters.map ? (map?.name ?? `Mapa ${filters.map}`) : undefined
    const lineText = lines.length === 1 ? `línea ${lines[0]}` : `líneas ${lines.join(', ')}`

    if (mapName && lines.length) return `${mapName}, ${lineText}`

    return mapName ?? (lines.length ? lineText.replace(/^./, first => first.toUpperCase()) : undefined)
}
