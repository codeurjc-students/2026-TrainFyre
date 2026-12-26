import { useState } from 'react'

import { useLineLabels, useMap, useMapSummaries } from '../hooks/useMapCatalog'
import { LineChoice, LineTags } from './LineChoice'
import { MapCatalog } from './MapCatalog'
import { MapSearch } from './MapSearch'
import { MapStatus } from './MapStatus'
import { Notice } from './Notice'
import styles from './LinePicker.module.css'

import type { NetworkLine } from '../model'

interface LinePickerProps {
    /** Identifiers of the lines selected at the start. */
    readonly selected: number[]
}

/** A line of which only the identifier is known: it is shown with a neutral code. */
function unknownLine(id: number): NetworkLine {
    return { id, externalId: '', shortName: `#${id}`, longName: '', type: 'OTHER', color: '46586A', textColor: 'FFFFFF' }
}

/**
 * Chooses lines by finding their map first. The chosen lines, of any map, stay as tags and are sent in `lines` fields,
 * also while the maps load or if they cannot be loaded.
 */
export function LinePicker({ selected }: LinePickerProps) {
    const catalog = useMapSummaries()
    // The lines that were already chosen take their names from the cache; the missing ones are looked up in the
    // background.
    const lineOf = useLineLabels(selected)
    const [ids, setIds] = useState(selected)
    const [seen, setSeen] = useState<ReadonlyMap<number, NetworkLine>>(new Map())
    const [mapId, setMapId] = useState<string>()
    const map = useMap(mapId)
    const mapLines = map.data?.lines ?? []

    const chosen = ids.map(id => seen.get(id) ?? lineOf(id) ?? unknownLine(id))

    function toggle(line: NetworkLine) {
        if (ids.includes(line.id)) {
            setIds(ids.filter(id => id !== line.id))
            return
        }

        setSeen(new Map(seen).set(line.id, line))
        setIds([...ids, line.id])
    }

    function toggleAll(select: boolean) {
        const remaining = ids.filter(id => !mapLines.some(line => line.id === id))

        setSeen(new Map([...seen, ...mapLines.map(line => [line.id, line] as const)]))
        setIds(select ? [...remaining, ...mapLines.map(line => line.id)] : remaining)
    }

    return (
        <fieldset className={styles.picker}>
            <legend>Líneas que quieres seguir</legend>

            <MapCatalog catalog={catalog}>
                {(maps, loadingMore) => !maps.length ? (
                    <Notice error>No hay mapas disponibles. Inténtalo más tarde.</Notice>
                ) : (
                    <div className={styles.block}>
                        <MapSearch
                            label="Mapa"
                            loadingMore={loadingMore}
                            hint="Elige un mapa para ver sus líneas y marcar las que quieras seguir."
                            maps={maps}
                            selectedId={mapId}
                            onSelect={choice => setMapId(choice?.id)}
                        />
                        <MapStatus mapId={mapId} resource={map} />
                        {map.data && (
                            <LineChoice
                                key={map.data.id}
                                lines={map.data.lines}
                                label={`Líneas de ${map.data.name}`}
                                isSelected={line => ids.includes(line.id)}
                                onToggle={toggle}
                                onToggleAll={toggleAll}
                            />
                        )}
                    </div>
                )}
            </MapCatalog>

            <div className={styles.block}>
                <h3>Tus líneas ({chosen.length})</h3>
                {chosen.length ? (
                    <LineTags lines={chosen} onRemove={toggle} />
                ) : (
                    <p className={styles.hint}>Todavía no has elegido ninguna línea.</p>
                )}
            </div>

            {ids.map(id => <input key={id} type="hidden" name="lines" value={id} />)}
        </fieldset>
    )
}
