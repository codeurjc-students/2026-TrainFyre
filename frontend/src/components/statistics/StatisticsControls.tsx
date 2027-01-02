import { useEffect, useState } from 'react'

import { granularities, granularityLabels } from '../../model'
import { LineSearch } from '../LineSearch'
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
    /** The period on screen, in words. */
    readonly period: string
    /** Go to the period before or after; nothing if there is none with statistics. */
    readonly onPrevious?: () => void
    readonly onNext?: () => void
    /** Whether it has the period arrows; on phones they are in the sticky bar and are not needed here. */
    readonly stepper?: boolean
    /** Any day of the period on screen, for the date picker; it is empty while the days with statistics are not known. */
    readonly date?: string
    /** The first and the last day that can be chosen. */
    readonly minDate?: string
    readonly maxDate?: string
    readonly onDate?: (date: string) => void
}

const TYPING_PAUSE_MS = 500

/** The date picker: with each period it starts from its date. It waits until typing stops to request the period and only accepts days with statistics, which also stops half-typed years («0002»). */
interface DateJumpProps {
    readonly date: string
    readonly minDate: string
    readonly maxDate: string
    readonly onDate?: (date: string) => void
}

function DateJump({ date, minDate, maxDate, onDate }: DateJumpProps) {
    const [draft, setDraft] = useState(date)
    const [started, setStarted] = useState(date)

    if (started !== date) {
        setStarted(date)
        setDraft(date)
    }

    useEffect(() => {
        if (!onDate || draft === date || draft < minDate || draft > maxDate) return

        const timer = setTimeout(() => onDate(draft), TYPING_PAUSE_MS)

        return () => clearTimeout(timer)
    }, [draft, date, minDate, maxDate, onDate])

    return (
        <label className={styles.jump}>
            <span>Ir a una fecha</span>
            <input type="date" value={draft} min={minDate} max={maxDate} onChange={event => setDraft(event.target.value)} />
        </label>
    )
}

/** What to see: map, optional line, size of the period and which one. Each change of these is kept in the address. */
export function StatisticsControls(props: StatisticsControlsProps) {
    const { catalog, mapId, onMap, lines, linesResource, lineId, onLine, granularity, onGranularity, period, onPrevious, onNext, stepper = true, date = '', minDate = '', maxDate = '', onDate } = props

    return (
        <div className={styles.controls}>
            <div className={styles.what}>
                <MapCatalog catalog={catalog}>
                    {(maps, loadingMore) => (
                        <MapSearch label="Mapa" maps={maps} loadingMore={loadingMore} selectedId={mapId} onSelect={map => map && onMap(map.id)} />
                    )}
                </MapCatalog>

                <MapStatus mapId={mapId} resource={linesResource} />

                {lines && lines.length > 0 && <LineSearch lines={lines} lineId={lineId} onLine={onLine} />}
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

                {stepper && <div className={styles.stepper}>
                    <Button onClick={onPrevious} disabled={!onPrevious} aria-label="Periodo anterior">Anterior</Button>
                    <output className={styles.period}>{period}</output>
                    <Button onClick={onNext} disabled={!onNext} aria-label="Periodo siguiente">Siguiente</Button>
                </div>}

                <DateJump date={date} minDate={minDate} maxDate={maxDate} onDate={onDate} />
            </div>
        </div>
    )
}
