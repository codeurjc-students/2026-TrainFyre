import { granularities, granularityLabels, routeName } from '../../model'
import { Field } from '../Field'
import { MapCatalog } from '../MapCatalog'
import { MapSearch } from '../MapSearch'
import { MapStatus } from '../MapStatus'
import { Button } from '../ui/Button'
import styles from './StatisticsControls.module.css'

import type { Granularity, NetworkLine, TransportMapSummary } from '../../model'

interface StatisticsControlsProps {
    readonly catalog: {
        readonly data?: TransportMapSummary[]
        readonly error: string
        readonly loading: boolean
        readonly reload: () => void
        readonly loadingMore?: boolean
    }
    readonly mapId: string | undefined
    readonly onMap: (mapId: string) => void
    readonly lines: readonly NetworkLine[] | undefined
    readonly linesResource: { readonly loading: boolean, readonly error: string, readonly reload: () => void }
    readonly lineId: number | undefined
    readonly onLine: (lineId: number | undefined) => void
    readonly granularity: Granularity
    readonly onGranularity: (granularity: Granularity) => void
    /** El periodo que se ve, en palabras. */
    readonly period: string
    readonly canNext: boolean
    readonly onStep: (steps: -1 | 1) => void
    /** Un día cualquiera del periodo que se ve, para el selector de fecha. */
    readonly date: string
    /** El último día que se puede elegir: hoy. */
    readonly maxDate: string
    readonly onDate: (date: string) => void
}

/** Qué ver: mapa, línea opcional, tamaño del periodo y cuál. Cada cambio de estos queda en la dirección. */
export function StatisticsControls(props: StatisticsControlsProps) {
    const { catalog, mapId, onMap, lines, linesResource, lineId, onLine, granularity, onGranularity, period, canNext, onStep, date, maxDate, onDate } = props

    return (
        <div className={styles.controls}>
            <div className={styles.what}>
                <MapCatalog catalog={catalog}>
                    {(maps, loadingMore) => (
                        <MapSearch label="Mapa" maps={maps} loadingMore={loadingMore} selectedId={mapId} onSelect={map => map && onMap(map.id)} />
                    )}
                </MapCatalog>

                <MapStatus mapId={mapId} resource={linesResource} />

                {lines && lines.length > 0 && (
                    <Field label="Línea">
                        <select value={lineId ?? ''} onChange={event => onLine(event.target.value ? Number(event.target.value) : undefined)}>
                            <option value="">Todo el mapa</option>
                            {lines.map(line => (
                                <option key={line.id} value={line.id}>{line.shortName} · {routeName(line.longName)}</option>
                            ))}
                        </select>
                    </Field>
                )}
            </div>

            <div className={styles.when}>
                <fieldset className={styles.segmented}>
                    <legend className="sr-only">Tamaño del periodo</legend>
                    {granularities.map(option => (
                        <label key={option}>
                            <input type="radio" name="periodo" checked={granularity === option} onChange={() => onGranularity(option)} />
                            {granularityLabels[option]}
                        </label>
                    ))}
                </fieldset>

                <div className={styles.stepper}>
                    <Button onClick={() => onStep(-1)} aria-label="Periodo anterior">Anterior</Button>
                    <output className={styles.period}>{period}</output>
                    <Button onClick={() => onStep(1)} disabled={!canNext} aria-label="Periodo siguiente">Siguiente</Button>
                </div>

                <label className={styles.jump}>
                    <span>Ir a una fecha</span>
                    <input type="date" value={date} max={maxDate} onChange={event => event.target.value && onDate(event.target.value)} />
                </label>
            </div>
        </div>
    )
}
