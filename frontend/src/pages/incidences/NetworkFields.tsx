import { useState } from 'react'

import { Field } from '../../components/Field'
import { LineChoice, LineTags } from '../../components/LineChoice'
import { MapCatalog } from '../../components/MapCatalog'
import { MapSearch } from '../../components/MapSearch'
import { MapStatus } from '../../components/MapStatus'
import { Notice } from '../../components/Notice'
import { FieldSkeleton, Loading } from '../../components/ui/Skeleton'
import { useMap, useMapSummaries, useNetworksOf } from '../../hooks/useMapCatalog'
import shared from '../../styles/shared.module.css'

import type { IncidenceDetails, NetworkLine, TransportMap, TransportMapSummary } from '../../model'

type AffectedNetwork = IncidenceDetails['affectedNetwork']

interface NetworkFieldsProps {
    readonly initial?: AffectedNetwork
}

interface ManualFieldsProps {
    readonly provider: string
    readonly mapExternalId: string
    readonly lineExternalIds: string
}

/** Los tres identificadores escritos a mano, para redes que todavía no están en el catálogo. */
function ManualFields({ provider, mapExternalId, lineExternalIds }: ManualFieldsProps) {
    return (
        <div className={shared.formGrid}>
            <Field label="Proveedor">
                <input name="provider" required defaultValue={provider} />
            </Field>
            <Field label="ID externo del mapa">
                <input name="mapExternalId" required defaultValue={mapExternalId} />
            </Field>
            <Field label="IDs externos de líneas" hint="Separados por comas. Ejemplo: C1, C2, C10.">
                <input name="lineExternalIds" required defaultValue={lineExternalIds} />
            </Field>
        </div>
    )
}

/** Una línea de la que solo se conoce el identificador externo: no está en el mapa elegido. */
function unknownLine(externalId: string): NetworkLine {
    return { id: -1, externalId, shortName: externalId, longName: '', type: 'OTHER', color: '46586A', textColor: 'FFFFFF' }
}

interface PickerFieldsProps {
    readonly maps: TransportMapSummary[]
    readonly loadingMore: boolean
    readonly mapId: string | undefined
    readonly lineIds: string[]
    readonly onMap: (map: TransportMapSummary | undefined) => void
    readonly onLines: (update: (ids: string[]) => string[]) => void
    /** Avisa de que el cambio de mapa quitó líneas marcadas. */
    readonly notice?: string
}

/** Mapa buscado por nombre, sus líneas para marcar y los campos ocultos con los identificadores. */
function PickerFields({ maps, loadingMore, mapId, lineIds, onMap, onLines, notice }: PickerFieldsProps) {
    const selected = maps.find(map => map.id === mapId)
    const detail = useMap(mapId)
    const lines = detail.data?.lines ?? []
    const chosen = lineIds.map(id => lines.find(line => line.externalId === id) ?? unknownLine(id))
    const without = (line: NetworkLine) => (ids: string[]) => ids.filter(id => id !== line.externalId)

    function toggleAll(select: boolean) {
        const own = new Set(lines.map(line => line.externalId))

        onLines(ids => (select ? [...ids.filter(id => !own.has(id)), ...own] : ids.filter(id => !own.has(id))))
    }

    function toggle(line: NetworkLine) {
        onLines(ids => (ids.includes(line.externalId) ? without(line)(ids) : [...ids, line.externalId]))
    }

    return (
        <>
            <MapSearch
                label="Mapa"
                maps={maps}
                loadingMore={loadingMore}
                selectedId={mapId}
                hint="Busca el mapa por su nombre; el proveedor y su identificador se rellenan solos."
                onSelect={onMap}
            />

            <Notice>{notice}</Notice>

            <MapStatus mapId={mapId} resource={detail} />

            {detail.data && (
                <div className={shared.block}>
                    <h2>Líneas de {detail.data.name}</h2>
                    <LineChoice
                        lines={detail.data.lines}
                        label={`Líneas de ${detail.data.name}`}
                        isSelected={line => lineIds.includes(line.externalId)}
                        onToggle={toggle}
                        onToggleAll={toggleAll}
                    />
                </div>
            )}

            {chosen.length > 0 && (
                <div className={shared.block}>
                    <h2>Líneas afectadas</h2>
                    <LineTags lines={chosen} onRemove={line => onLines(without(line))} />
                </div>
            )}

            <input type="hidden" name="provider" value={selected?.provider ?? ''} />
            <input type="hidden" name="mapExternalId" value={selected?.externalId ?? ''} />
            <input type="hidden" name="lineExternalIds" value={lineIds.join(', ')} />
        </>
    )
}

/** Sin el mapa de la incidencia en el catálogo, o sin mapas que elegir, solo se puede escribir a mano. */
function needsManualEntry(maps: TransportMapSummary[], initial: AffectedNetwork | undefined, initialMap: TransportMap | undefined): boolean {
    return !initialMap && (!maps.length || initial !== undefined)
}

/** Lo que ya se sabe de la red, para precargar los campos a mano. */
function manualValues(
    map: TransportMapSummary | undefined,
    initial: AffectedNetwork | undefined,
    lineIds: string[],
): ManualFieldsProps {
    return {
        provider: map?.provider ?? initial?.provider ?? '',
        mapExternalId: map?.externalId ?? initial?.mapExternalId ?? '',
        lineExternalIds: lineIds.join(', '),
    }
}

interface ChooserProps {
    readonly maps: TransportMapSummary[]
    readonly loadingMore: boolean
    readonly initial?: AffectedNetwork
    /** El mapa de la incidencia que se edita, ya resuelto por su origen. */
    readonly initialMap?: TransportMap
}

function Chooser({ maps: loaded, loadingMore, initial, initialMap }: ChooserProps) {
    // El mapa de la incidencia puede estar en una página del listado que aún no ha llegado.
    const maps = initialMap && !loaded.some(map => map.id === initialMap.id) ? [initialMap, ...loaded] : loaded
    const [manual, setManual] = useState(() => needsManualEntry(loaded, initial, initialMap))
    const [mapId, setMapId] = useState(initialMap?.id)
    const [lineIds, setLineIds] = useState(initial?.lineExternalIds ?? [])
    const [notice, setNotice] = useState('')
    const selected = maps.find(map => map.id === mapId)

    function chooseMap(map: TransportMapSummary | undefined) {
        if (map?.id === mapId) return

        setNotice(lineIds.length ? 'Se han quitado las líneas marcadas del mapa anterior.' : '')
        setMapId(map?.id)
        setLineIds([])
    }

    return (
        <>
            {manual ? (
                <ManualFields {...manualValues(selected, initial, lineIds)} />
            ) : (
                <PickerFields maps={maps} loadingMore={loadingMore} mapId={mapId} lineIds={lineIds} onMap={chooseMap} onLines={setLineIds} notice={notice} />
            )}

            <label className="check">
                <input type="checkbox" checked={manual} onChange={event => setManual(event.target.checked)} />
                <span>Escribir los identificadores a mano</span>
            </label>
        </>
    )
}

/**
 * Qué red afecta la incidencia: se busca el mapa por su nombre y se marcan sus líneas. Los campos
 * del formulario siguen siendo los identificadores externos que espera la API.
 */
export function NetworkFields({ initial }: NetworkFieldsProps) {
    const catalog = useMapSummaries()
    const initialMaps = useNetworksOf(initial ? [initial] : [])

    if (initial && initialMaps.loading) return <Loading label="Cargando los mapas…"><FieldSkeleton /></Loading>

    return (
        <MapCatalog
            catalog={catalog}
            fallback={
                <ManualFields
                    provider={initial?.provider ?? ''}
                    mapExternalId={initial?.mapExternalId ?? ''}
                    lineExternalIds={initial?.lineExternalIds.join(', ') ?? ''}
                />
            }
        >
            {(maps, loadingMore) => (
                <Chooser maps={maps} loadingMore={loadingMore} initial={initial} initialMap={initial ? initialMaps.data?.[0] : undefined} />
            )}
        </MapCatalog>
    )
}
