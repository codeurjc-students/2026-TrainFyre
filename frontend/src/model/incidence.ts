import { localInput } from './datetime'
import { isUuid } from './validation'

import type { Filters, Incidence } from './types'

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
            (!filters.line || row.affectedNetwork.lineExternalIds.includes(filters.line.trim())) &&
            (!filters.severity || row.classification.severity === filters.severity) &&
            (!filters.cause || row.classification.cause === filters.cause) &&
            (!filters.from || date >= filters.from) &&
            (!filters.to || date <= filters.to)
        )
    })
}
