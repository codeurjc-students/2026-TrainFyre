import { useEffect, useMemo, useState } from 'react'

import { granularities, granularityLabels, routeName } from '../../model'

import { MapCatalog } from '../MapCatalog'
import { MapSearch } from '../MapSearch'
import type { SearchLabels } from '../MapSearch'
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
    /** Si lleva las flechas de periodo; en el móvil van en la barra fija y aquí sobran. */
    readonly stepper?: boolean
    /** Un día cualquiera del periodo que se ve, para el selector de fecha. */
    readonly date: string
    /** El último día que se puede elegir: hoy. */
    readonly maxDate: string
    readonly onDate: (date: string) => void
}

/** Antes de esta fecha no hay estadísticas posibles; también corta los años a medio teclear («0002»). */
export const MIN_DATE = '2000-01-01'
const TYPING_PAUSE_MS = 500

/** El selector de fecha (se vuelve a montar con cada periodo, para partir de su fecha): espera a que se deje de teclear para pedir el periodo y no acepta fechas absurdas. */
function DateJump({ date, maxDate, onDate }: { readonly date: string, readonly maxDate: string, readonly onDate: (date: string) => void }) {
    const [draft, setDraft] = useState(date)

    useEffect(() => {
        if (draft === date || draft < MIN_DATE || draft > maxDate) return

        const timer = setTimeout(() => onDate(draft), TYPING_PAUSE_MS)

        return () => clearTimeout(timer)
    }, [draft, date, maxDate, onDate])


    return (
        <label className={styles.jump}>
            <span>Ir a una fecha</span>
            <input type="date" value={draft} min={MIN_DATE} max={maxDate} onChange={event => setDraft(event.target.value)} />
        </label>
    )
}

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

/** Las líneas del mapa se buscan por su código o su recorrido; vaciar el campo vuelve a todo el mapa. Con 200 líneas, una lista nativa no se puede usar en el móvil. */
function LineSearch({ lines, lineId, onLine }: LineSearchProps) {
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

/** Qué ver: mapa, línea opcional, tamaño del periodo y cuál. Cada cambio de estos queda en la dirección. */
export function StatisticsControls(props: StatisticsControlsProps) {
    const { catalog, mapId, onMap, lines, linesResource, lineId, onLine, granularity, onGranularity, period, canNext, onStep, stepper = true, date, maxDate, onDate } = props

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
                    <Button onClick={() => onStep(-1)} aria-label="Periodo anterior">Anterior</Button>
                    <output className={styles.period}>{period}</output>
                    <Button onClick={() => onStep(1)} disabled={!canNext} aria-label="Periodo siguiente">Siguiente</Button>
                </div>}

                <DateJump key={date} date={date} maxDate={maxDate} onDate={onDate} />
            </div>
        </div>
    )
}
