import { useState } from 'react'

import { useMediaQuery } from '../../hooks/useMediaQuery'
import { averageOf, formatSeconds, formatSecondsShort, periodLabel, shortPeriodLabel } from '../../model'
import { ColumnChart } from './ColumnChart'
import { Frame } from './Frame'
import styles from './Evolution.module.css'

import type { SeriesPoint } from '../../hooks/useStatistics'
import type { Granularity } from '../../model'

type Metric = 'incidences' | 'affected'

interface EvolutionProps {
    readonly series: readonly SeriesPoint[]
    readonly granularity: Granularity
    /** Primer día del periodo que se está viendo. */
    readonly selected: string
    readonly onSelect: (start: string) => void
    /** Sin tarjeta ni título propios: dentro de una sección plegable. */
    readonly bare?: boolean
}

/** Por debajo de este ancho las columnas son tan estrechas que solo caben las cifras cortas. */
const TIGHT = '(max-width: 26rem)'

const METRICS: readonly { readonly value: Metric, readonly label: string }[] = [
    { value: 'incidences', label: 'Incidencias' },
    { value: 'affected', label: 'Tiempo afectado' },
]

function valueOf(point: SeriesPoint, metric: Metric): number | null {
    if (!point.statistic) return null

    return metric === 'incidences' ? point.statistic.metrics.incidenceCount : point.statistic.metrics.affectedSeconds
}

/** Los periodos más recientes del mismo mapa o línea, para ver si mejora o empeora; elegir uno lo abre. */
export function Evolution({ series, granularity, selected, onSelect, bare }: EvolutionProps) {
    const [metric, setMetric] = useState<Metric>('incidences')
    const tight = useMediaQuery(TIGHT)
    const columns = series.map(point => ({
        key: point.start,
        label: periodLabel(granularity, point.start),
        short: shortPeriodLabel(granularity, point.start),
        value: valueOf(point, metric),
        selected: point.start === selected,
    }))

    const format = metric === 'incidences' ? String : formatSeconds
    const average = averageOf(columns.map(column => column.value))
    const shownAverage = columns.filter(column => column.value !== null).length > 1 ? average : undefined

    return (
        <Frame title="Evolución" bare={bare}>
            <fieldset className={styles.choice}>
                <legend className="sr-only">Qué se mide</legend>
                {METRICS.map(option => (
                    <label key={option.value} className={styles.option}>
                        <input type="radio" name="evolucion" checked={metric === option.value} onChange={() => setMetric(option.value)} />
                        {option.label}
                    </label>
                ))}
            </fieldset>
            <ColumnChart
                label={metric === 'incidences' ? 'Incidencias por periodo' : 'Tiempo afectado por periodo'}
                columns={columns}
                format={format}
                reference={shownAverage}
                formatShort={metric === 'incidences' ? String : formatSecondsShort}
                showValues={metric === 'incidences' || !tight}
                onSelect={onSelect}
            />
            <p className={styles.hint}>
                {shownAverage !== undefined && `La línea discontinua es la media de estos periodos: ${format(Math.round(shownAverage))}. `}
                Elige un periodo para verlo. Una columna discontinua es un periodo sin estadísticas.
            </p>
        </Frame>
    )
}
