import { useMemo } from 'react'

import { routeName } from '../model'
import { MapSearch } from './MapSearch'

import type { NetworkLine } from '../model'
import type { SearchLabels } from './MapSearch'

const LINE_LABELS: SearchLabels = {
    placeholder: 'Todo el mapa. Busca una línea por su código',
    found: count => (count === 1 ? '1 línea encontrada.' : `${count} líneas encontradas.`),
    none: query => {
        const within = query ? ` con «${query.trim()}»` : ''

        return `No encontramos ninguna línea${within}. Prueba con su código, por ejemplo N18.`
    },
    loadingMore: 'Cargando más líneas…',
}

interface LineSearchProps {
    readonly lines: readonly NetworkLine[]
    readonly lineId: number | undefined
    readonly onLine: (lineId: number | undefined) => void
}

/** The lines of the map are searched by their code or their route; emptying the field goes back to the whole map. With 200 lines, a native list cannot be used on phones. */
export function LineSearch({ lines, lineId, onLine }: LineSearchProps) {
    const options = useMemo(() => lines.map(line => ({
        id: String(line.id),
        provider: '',
        externalId: line.externalId,
        name: `${line.shortName} · ${routeName(line.longName)}`,
        timezone: '',
        country: '',
        website: null,
        lastUpdatedAt: '',
    })), [lines])

    return (
        <MapSearch
            label="Línea"
            maps={options}
            selectedId={lineId === undefined ? undefined : String(lineId)}
            clearable
            labels={LINE_LABELS}
            onSelect={choice => onLine(choice ? Number(choice.id) : undefined)}
        />
    )
}
