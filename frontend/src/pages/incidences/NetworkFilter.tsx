import { useState } from 'react'

import { LineChoice } from '../../components/LineChoice'
import { MapCatalog } from '../../components/MapCatalog'
import { MapSearch } from '../../components/MapSearch'
import { MapStatus } from '../../components/MapStatus'
import { Notice } from '../../components/Notice'
import { useMap, useMapSummaries } from '../../hooks/useMapCatalog'
import shared from '../../styles/shared.module.css'

import type { Filters, NetworkLine } from '../../model'

interface NetworkFilterProps {
    readonly filters: Filters
    readonly onChange: <K extends keyof Filters>(key: K, value: Filters[K]) => void
}

/** Filters by map and, to narrow it down, by one or several of its lines; without checked lines, all of them. */
export function NetworkFilter({ filters, onChange }: NetworkFilterProps) {
    const catalog = useMapSummaries()
    const selected = catalog.data?.find(map => map.provider === filters.provider && map.externalId === filters.map)
    const detail = useMap(selected?.id)
    const [notice, setNotice] = useState('')

    function toggle(line: NetworkLine) {
        setNotice('')
        onChange(
            'line',
            filters.line.includes(line.externalId)
                ? filters.line.filter(id => id !== line.externalId)
                : [...filters.line, line.externalId],
        )
    }

    return (
        <MapCatalog catalog={catalog}>
            {(maps, loadingMore) => (
                <>
                    <MapSearch
                        label="Mapa"
                        maps={maps}
                        loadingMore={loadingMore}
                        selectedId={selected?.id}
                        clearable
                        onSelect={map => {
                            setNotice(filters.line.length ? 'Se han quitado las líneas marcadas del mapa anterior.' : '')
                            onChange('provider', map?.provider ?? '')
                            onChange('map', map?.externalId ?? '')
                            onChange('line', [])
                        }}
                    />

                    <Notice>{notice}</Notice>

                    <MapStatus mapId={selected?.id} resource={detail} />

                    {detail.data && (
                        <div className={shared.block}>
                            <h2>Líneas de {detail.data.name}</h2>
                            <p className={`${shared.muted} ${shared.small}`}>
                                {filters.line.length
                                    ? 'Solo se muestran las incidencias de las líneas marcadas.'
                                    : 'Sin líneas marcadas: se muestran todas las del mapa.'}
                            </p>
                            <LineChoice
                                key={detail.data.id}
                                lines={detail.data.lines}
                                label={`Líneas de ${detail.data.name}`}
                                isSelected={line => filters.line.includes(line.externalId)}
                                onToggle={toggle}
                                onToggleAll={select => onChange('line', select ? detail.data!.lines.map(line => line.externalId) : [])}
                            />
                        </div>
                    )}
                </>
            )}
        </MapCatalog>
    )
}
